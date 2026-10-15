package com.bookclub.app.feature.badges

import com.bookclub.app.app.BadgeAwardTracker
import com.bookclub.app.app.BadgesLoadState
import com.bookclub.app.app.MutationIntentStore
import com.bookclub.app.app.MutationPhase
import com.bookclub.app.app.SessionState
import com.bookclub.app.app.SessionStore
import com.bookclub.app.app.badgeSeenIntent
import com.bookclub.app.app.item
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.product.badges.BadgeDefinition
import com.bookclub.app.core.product.ProductRepository
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class BadgesController(
    private val store: SessionStore,
    private val productRepository: ProductRepository,
    private val copy: ProductCopy,
    private val mutationIntents: MutationIntentStore,
) {
    private val mutableState = store.mutableState
    private val viewModelScope = store.scope
    private var sessionGeneration: Long by store::sessionGeneration

    private var badgesLoadJob: Job? = null
    private var badgesLoadGeneration = 0L
    private var badgesRefreshRequestedAfterCurrent = false
    private val badgesAwardTracker = BadgeAwardTracker()
    private val pendingBadgeSeenMutationIds = mutableMapOf<String, String>()
    private val badgeSeenAcknowledgementJobs = mutableMapOf<String, Job>()
    private val confirmedBadgeSeenAt = mutableMapOf<String, String>()
    private var badgeAwardDismissalInFlight = false
    private val badgeAwardDismissalBatchIds = mutableSetOf<String>()

    fun loadBadges(force: Boolean = false) {
        if (mutableState.value.session !is SessionState.Authenticated) return
        if (!force && mutableState.value.product.badges.state == BadgesLoadState.Loaded) return
        if (badgesLoadJob?.isActive == true) {
            if (!force) return
            badgesRefreshRequestedAfterCurrent = true
            return
        }
        val generation = ++badgesLoadGeneration
        val capturedSessionGeneration = sessionGeneration
        badgesLoadJob = viewModelScope.launch {
            mutableState.update { current ->
                val badges = current.product.badges
                current.copy(product = current.product.copy(badges = badges.copy(
                    state = if (badges.items.isEmpty()) BadgesLoadState.Loading else BadgesLoadState.Refreshing,
                    errorMessage = null,
                )))
            }
            try {
                val response = productRepository.getBadges()
                if (generation != badgesLoadGeneration || capturedSessionGeneration != sessionGeneration) return@launch
                val currentBadges = mutableState.value.product.badges
                val normalizedItems = mergeConfirmedBadgeSeenAt(response.items)
                // The server-owned seenAt value determines whether an earned badge is
                // pending. Every unseen earned badge is eligible on the first response;
                // the tracker only suppresses IDs already shown in this session.
                val unseenAwards = badgesAwardTracker.unseenAwards(normalizedItems)
                val queuedIds = currentBadges.awardQueue.mapTo(mutableSetOf()) { it.id }
                val queued = currentBadges.awardQueue + unseenAwards.filter { it.id !in queuedIds }
                val latestById = normalizedItems.associateBy { it.id }
                val awardQueue = queued.mapNotNull { queuedItem ->
                    val latest = latestById[queuedItem.id] ?: queuedItem
                    if (latest.seenAt != null && !badgesAwardTracker.isPresented(queuedItem.id)) null else latest
                }
                val shouldPresentNewAwards = unseenAwards.isNotEmpty() &&
                    currentBadges.awardQueue.isEmpty() && !badgeAwardDismissalInFlight
                retryPendingBadgeSeenAcknowledgements(normalizedItems, capturedSessionGeneration)
                mutableState.update { current ->
                    current.copy(product = current.product.copy(badges = current.product.badges.copy(
                        items = normalizedItems,
                        families = response.families,
                        state = BadgesLoadState.Loaded,
                        errorMessage = null,
                        selectedId = current.product.badges.selectedId
                            ?.takeIf { id -> normalizedItems.any { it.id == id } },
                        awardQueue = awardQueue,
                        isAwardPresented = if (awardQueue.isEmpty() && !badgeAwardDismissalInFlight) {
                            false
                        } else {
                            current.product.badges.isAwardPresented || shouldPresentNewAwards
                        },
                    )))
                }
                finishBadgesLoad()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                if (generation != badgesLoadGeneration || capturedSessionGeneration != sessionGeneration) return@launch
                mutableState.update { current ->
                    current.copy(product = current.product.copy(badges = current.product.badges.copy(
                        state = BadgesLoadState.Failed,
                        errorMessage = copy.text("badgesFailedBody", current.language),
                    )))
                }
                finishBadgesLoad()
            }
        }
    }

    private fun finishBadgesLoad() {
        if (badgesRefreshRequestedAfterCurrent) {
            badgesRefreshRequestedAfterCurrent = false
            badgesLoadJob = null
            loadBadges(force = true)
        } else {
            badgesLoadJob = null
        }
    }

    fun dismissBadgeAward() {
        val queue = mutableState.value.product.badges.awardQueue
        val visibleIDs = badgesAwardTracker.presentedIds(queue).ifEmpty {
            queue.firstOrNull()?.id?.let(::setOf) ?: emptySet()
        }
        dismissBadgeAward(ids = visibleIDs.toList())
    }

    /**
     * Closes the native award dialog for the IDs that were visible when dismissal
     * began. A badge earned while the dialog exits remains queued for its own dialog.
     */
    fun dismissBadgeAward(ids: List<String>?) {
        val current = mutableState.value.product.badges
        if (current.awardQueue.isEmpty()) {
            badgeAwardDismissalInFlight = false
            badgeAwardDismissalBatchIds.clear()
            mutableState.update { state ->
                state.copy(product = state.product.copy(badges = state.product.badges.copy(isAwardPresented = false)))
            }
            return
        }
        badgeAwardDismissalBatchIds.clear()
        val requestedIDs = ids?.toSet() ?: current.awardQueue.mapTo(mutableSetOf()) { it.id }
        badgeAwardDismissalBatchIds += current.awardQueue.map { it.id }.filter(requestedIDs::contains)
        current.awardQueue.filter { it.id in badgeAwardDismissalBatchIds }.forEach(::presentBadgeAward)
        if (badgeAwardDismissalBatchIds.isEmpty()) {
            mutableState.update { state ->
                state.copy(product = state.product.copy(badges = state.product.badges.copy(isAwardPresented = true)))
            }
            return
        }
        badgeAwardDismissalInFlight = true
        mutableState.update { current ->
            current.copy(product = current.product.copy(badges = current.product.badges.copy(
                isAwardPresented = false,
            )))
        }
    }

    fun advanceBadgeAward() {
        if (badgeAwardDismissalBatchIds.isEmpty()) {
            badgeAwardDismissalInFlight = false
            mutableState.update { current ->
                current.copy(product = current.product.copy(badges = current.product.badges.copy(isAwardPresented = false)))
            }
            return
        }
        val dismissed = badgeAwardDismissalBatchIds.toSet()
        mutableState.update { current ->
            val badges = current.product.badges
            val remaining = badges.awardQueue.filter { it.id !in dismissed }
            current.copy(product = current.product.copy(badges = badges.copy(
                awardQueue = remaining,
                isAwardPresented = remaining.isNotEmpty(),
            )))
        }
        badgeAwardDismissalBatchIds.clear()
        badgeAwardDismissalInFlight = false
    }

    /** Called by the native dialog after an award page is actually visible. */
    fun badgeAwardDidAppear(id: String) {
        mutableState.value.product.badges.awardQueue.firstOrNull { it.id == id }
            ?.let(::presentBadgeAward)
    }

    /** Called when the visible award is dismissed on Android's native dialog. */
    private fun presentBadgeAward(item: BadgeDefinition) {
        if (item.earnedAt == null || item.seenAt != null) return
        if (badgesAwardTracker.markPresented(item.id)) {
            startBadgeSeenAcknowledgement(item)
        }
    }

    private fun startBadgeSeenAcknowledgement(item: BadgeDefinition) {
        val id = item.id
        if (item.earnedAt == null || item.seenAt != null || badgeSeenAcknowledgementJobs[id] != null) return
        val intent = badgeSeenIntent(id)
        val mutationId = runCatching {
            if (mutationIntents.isExpired(intent)) {
                // This acknowledgement starts only after a fresh GET still reports
                // seenAt = null. Reconcile that authoritative projection explicitly,
                // then begin a new idempotency window instead of replaying an expired ID.
                mutationIntents.reconcileExpired(intent)
            } else {
                mutationIntents.idFor(intent)
            }
        }.getOrElse { return }
        pendingBadgeSeenMutationIds[id] = mutationId
        val requestSessionGeneration = sessionGeneration
        val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
            try {
                val receipt = productRepository.markBadgeSeen(id, mutationId)
                check(receipt.id == id) { "markBadgeSeen returned a different badge" }
                if (requestSessionGeneration != sessionGeneration) return@launch
                // A fresh GET can win the race with this older POST response. Keep
                // the server-confirmed timestamp already published by that GET.
                if (mutableState.value.product.badges.items.firstOrNull { it.id == id }?.seenAt != null) {
                    pendingBadgeSeenMutationIds.remove(id)
                    mutationIntents.latest(intent)?.let { recovery ->
                        mutationIntents.mark(recovery, MutationPhase.Completed)
                    }
                    return@launch
                }
                confirmedBadgeSeenAt[id] = receipt.seenAt
                pendingBadgeSeenMutationIds.remove(id)
                mutationIntents.complete(intent)
                mutableState.update { current ->
                    current.copy(product = current.product.copy(badges = current.product.badges.copy(
                        items = current.product.badges.items.map { badge ->
                            if (badge.id == id) badge.copy(seenAt = receipt.seenAt) else badge
                        },
                        awardQueue = current.product.badges.awardQueue.map { badge ->
                            if (badge.id == id) badge.copy(seenAt = receipt.seenAt) else badge
                        },
                    )))
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                if (requestSessionGeneration != sessionGeneration) return@launch
                if (!mutationIntents.hasAmbiguousOutcome(error)) {
                    // A server response or malformed receipt has a known outcome;
                    // retain the presentation suppression without replaying it.
                    pendingBadgeSeenMutationIds.remove(id)
                }
                mutationIntents.fail(intent, error)
            } finally {
                if (requestSessionGeneration == sessionGeneration &&
                    badgeSeenAcknowledgementJobs[id] === coroutineContext[Job]
                ) {
                    badgeSeenAcknowledgementJobs.remove(id)
                }
            }
        }
        badgeSeenAcknowledgementJobs[id] = job
        job.start()
    }

    private fun mergeConfirmedBadgeSeenAt(items: List<BadgeDefinition>): List<BadgeDefinition> {
        val normalizedItems = items.distinctBy { it.id }
        return normalizedItems.map { item ->
            if (item.seenAt != null) {
                confirmedBadgeSeenAt[item.id] = item.seenAt
                pendingBadgeSeenMutationIds.remove(item.id)
                mutationIntents.latest(badgeSeenIntent(item.id))?.let { recovery ->
                    mutationIntents.mark(recovery, MutationPhase.Completed)
                }
                badgeSeenAcknowledgementJobs[item.id]?.cancel()
                item
            } else {
                val intent = badgeSeenIntent(item.id)
                if (pendingBadgeSeenMutationIds[item.id] == null) {
                    mutationIntents.latest(intent)
                        ?.takeIf { it.phase == MutationPhase.Pending || it.phase == MutationPhase.Retryable }
                        ?.let { pendingBadgeSeenMutationIds[item.id] = it.mutationId }
                }
                confirmedBadgeSeenAt[item.id]?.let { item.copy(seenAt = it) } ?: item
            }
        }
    }

    private fun retryPendingBadgeSeenAcknowledgements(
        items: List<BadgeDefinition>,
        requestSessionGeneration: Long,
    ) {
        if (requestSessionGeneration != sessionGeneration) return
        items.filter { it.earnedAt != null && it.seenAt == null }
            .filter { pendingBadgeSeenMutationIds[it.id] != null }
            .forEach(::startBadgeSeenAcknowledgement)
    }

    /** Sign-out reset, moved verbatim from the facade's SignedOut branch. */
    fun resetForSignOut() {
        badgesRefreshRequestedAfterCurrent = false
        badgesAwardTracker.clear()
        badgeSeenAcknowledgementJobs.values.forEach(Job::cancel)
        badgeSeenAcknowledgementJobs.clear()
        pendingBadgeSeenMutationIds.clear()
        confirmedBadgeSeenAt.clear()
        badgeAwardDismissalInFlight = false
        badgeAwardDismissalBatchIds.clear()
        badgesLoadGeneration += 1L
        badgesLoadJob?.cancel()
    }
}
