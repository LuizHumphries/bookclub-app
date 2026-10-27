package com.bookclub.app.feature.badges.state

import com.bookclub.app.core.auth.pendingmutations.PendingMutationAccountScope
import com.bookclub.app.core.auth.pendingmutations.PendingMutationJournal
import com.bookclub.app.feature.badges.models.BadgeDefinition
import com.bookclub.app.feature.badges.models.BadgeFamilyProgress
import com.bookclub.app.feature.badges.services.BadgesFetching
import java.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.coroutineContext

/** One account-owned collection, award queue and durable seen-acknowledgement owner. */
class BadgesStore(
    internal val service: BadgesFetching,
    internal val pendingMutationJournal: PendingMutationJournal? = null,
    accountID: String? = null,
    pendingMutationAccountScope: PendingMutationAccountScope? = null,
    internal val scope: CoroutineScope,
) {
    internal val initialAccountID = accountID?.trim()?.takeIf(String::isNotEmpty)
    internal var boundAccountID = initialAccountID.orEmpty()
    internal val pendingMutationAccountScope = pendingMutationAccountScope ?: initialAccountID?.let {
        PendingMutationAccountScope(it, pendingMutationJournal)
    }

    /** StateFlow is the native observation adapter for the same Swift observable fields. */
    data class Snapshot(
        val items: List<BadgeDefinition> = emptyList(),
        val families: List<BadgeFamilyProgress> = emptyList(),
        val state: BadgesLoadState = BadgesLoadState.Idle,
        val error: Throwable? = null,
        val selectedID: String? = null,
        val awardQueue: List<BadgeDefinition> = emptyList(),
        val isAwardPresented: Boolean = false,
    )

    internal val mutableSnapshot = MutableStateFlow(Snapshot())
    val snapshots = mutableSnapshot.asStateFlow()
    val items get() = snapshots.value.items
    val families get() = snapshots.value.families
    val state get() = snapshots.value.state
    val error get() = snapshots.value.error
    val selectedID get() = snapshots.value.selectedID
    val awardQueue get() = snapshots.value.awardQueue
    val isAwardPresented get() = snapshots.value.isAwardPresented

    internal var request: Job? = null
    internal var requestOwnerID = 0L
    internal var nextRequestOwnerID = 0L
    internal var generation = 0L
    internal var refreshRequestedAfterCurrent = false
    internal var sessionGeneration = 0L
    internal val seenAcknowledgementTasks = mutableMapOf<String, Job>()
    internal val pendingSeenMutationIDs = mutableMapOf<String, String>()
    internal val presentedAwardIDs = mutableSetOf<String>()
    internal val confirmedSeenAtByID = mutableMapOf<String, String>()
    internal var awardDismissalInFlight = false
    internal val dismissalBatchIDs = mutableSetOf<String>()

    val isInitialLoading get() = state == BadgesLoadState.Idle || (state == BadgesLoadState.Loading && items.isEmpty())
    val isRefreshing get() = state == BadgesLoadState.Refreshing
    val hasLoaded get() = state == BadgesLoadState.Loaded || state == BadgesLoadState.Refreshing ||
        (state == BadgesLoadState.Failed && items.isNotEmpty())
    val isSuccessfulEmpty get() = hasLoaded && items.isEmpty()
    val earnedItems: List<BadgeDefinition>
        get() = items.withIndex().filter { it.value.earnedAt != null }
            .sortedWith(compareByDescending<IndexedValue<BadgeDefinition>> {
                runCatching { Instant.parse(it.value.earnedAt) }.getOrNull() ?: Instant.MIN
            }.thenBy { it.index }.thenBy { it.value.id }).map { it.value }
    val featuredItem get() = items.firstOrNull { it.earnedAt != null }
    val selectedItem get() = items.firstOrNull { it.id == selectedID }
    val currentAward get() = awardQueue.firstOrNull()

    fun dismissAwardPresentation(ids: List<String>? = null) {
        if (awardQueue.isEmpty()) {
            mutableSnapshot.update { it.copy(isAwardPresented = false) }
            awardDismissalInFlight = false
            return
        }
        val requestedIDs = ids?.toSet() ?: awardQueue.mapTo(mutableSetOf()) { it.id }
        dismissalBatchIDs.clear()
        dismissalBatchIDs += awardQueue.map { it.id }.filter(requestedIDs::contains)
        awardQueue.filter { it.id in dismissalBatchIDs }.forEach { awardDidAppear(it.id) }
        if (dismissalBatchIDs.isEmpty()) {
            mutableSnapshot.update { it.copy(isAwardPresented = true) }
            return
        }
        mutableSnapshot.update { it.copy(isAwardPresented = false) }
        awardDismissalInFlight = true
    }

    fun advanceAwardQueue() {
        if (dismissalBatchIDs.isEmpty()) {
            mutableSnapshot.update { it.copy(isAwardPresented = false) }
            awardDismissalInFlight = false
            return
        }
        mutableSnapshot.update {
            val remaining = it.awardQueue.filterNot { item -> item.id in dismissalBatchIDs }
            it.copy(awardQueue = remaining, isAwardPresented = remaining.isNotEmpty())
        }
        dismissalBatchIDs.clear()
        awardDismissalInFlight = false
    }

    fun awardDidAppear(id: String) {
        val item = awardQueue.firstOrNull { it.id == id } ?: return
        if (item.earnedAt == null || item.seenAt != null || id in presentedAwardIDs || id in seenAcknowledgementTasks) return
        presentedAwardIDs += id
        startSeenAcknowledgement(item)
    }

    suspend fun loadIfNeeded() {
        if (state != BadgesLoadState.Idle) return waitForRequest()
        refresh()
    }

    suspend fun refresh() {
        if (state == BadgesLoadState.SessionLost) return
        request?.let {
            refreshRequestedAfterCurrent = true
            it.join()
            return
        }
        val ownerID = ++nextRequestOwnerID
        val task = scope.launch(start = CoroutineStart.LAZY) {
            try {
                runRefreshLoop()
            } finally {
                finishRequest(ownerID)
            }
        }
        requestOwnerID = ownerID
        request = task
        task.start()
        task.join()
    }

    internal fun finishRequest(ownerID: Long) {
        if (requestOwnerID != ownerID) return
        request = null
        requestOwnerID = 0
    }

    internal suspend fun runRefreshLoop() {
        do {
            refreshRequestedAfterCurrent = false
            performRefreshRequest()
        } while (refreshRequestedAfterCurrent && state != BadgesLoadState.SessionLost)
    }

    internal suspend fun performRefreshRequest() {
        val requestGeneration = ++generation
        mutableSnapshot.update { it.copy(state = if (it.items.isEmpty()) BadgesLoadState.Loading else BadgesLoadState.Refreshing, error = null) }
        try {
            val response = service.getBadges()
            coroutineContext.ensureActive()
            publish(response, requestGeneration)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            publish(error, requestGeneration)
        }
    }

    fun clearForSessionLoss() {
        generation++
        sessionGeneration++
        request?.cancel()
        request = null
        requestOwnerID = 0
        refreshRequestedAfterCurrent = false
        seenAcknowledgementTasks.values.toList().forEach(Job::cancel)
        seenAcknowledgementTasks.clear()
        pendingMutationJournal?.clear(activeAccountID)
        boundAccountID = ""
        pendingSeenMutationIDs.clear()
        presentedAwardIDs.clear()
        confirmedSeenAtByID.clear()
        awardDismissalInFlight = false
        dismissalBatchIDs.clear()
        mutableSnapshot.value = Snapshot(state = BadgesLoadState.SessionLost)
    }

    fun bindPendingMutationAccount(accountID: String?) {
        val next = accountID?.trim().orEmpty()
        if (next == boundAccountID) return
        sessionGeneration++
        generation++
        request?.cancel()
        request = null
        requestOwnerID = 0
        refreshRequestedAfterCurrent = false
        seenAcknowledgementTasks.values.toList().forEach(Job::cancel)
        seenAcknowledgementTasks.clear()
        pendingSeenMutationIDs.clear()
        presentedAwardIDs.clear()
        confirmedSeenAtByID.clear()
        pendingMutationAccountScope?.bind(accountID)
        boundAccountID = next
        // ViewModel outlives sign-out on Android; Swift reconstructs this store.
        mutableSnapshot.value = Snapshot(state = if (next.isEmpty()) BadgesLoadState.SessionLost else BadgesLoadState.Idle)
    }

    fun clearPendingMutationJournal() {
        pendingSeenMutationIDs.clear()
        pendingMutationJournal?.clear(activeAccountID)
    }

    fun select(id: String?) {
        if (id != null && items.none { it.id == id }) return
        mutableSnapshot.update { it.copy(selectedID = if (it.selectedID == id) null else id) }
    }

    fun selectInitial(id: String) {
        if (items.any { it.id == id }) mutableSnapshot.update { it.copy(selectedID = id) }
    }

    fun clearSelection() { mutableSnapshot.update { it.copy(selectedID = null) } }
    suspend fun waitForRequest() { request?.join() }
}
