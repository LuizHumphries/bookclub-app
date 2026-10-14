package com.bookclub.app.feature.reactions

import com.bookclub.app.app.MutationIntent
import com.bookclub.app.app.MutationIntentStore
import com.bookclub.app.app.ReactionFeedHelpers
import com.bookclub.app.app.SessionHelpers
import com.bookclub.app.app.SessionState
import com.bookclub.app.app.SessionStore
import com.bookclub.app.app.pageReactionAudienceIntent
import com.bookclub.app.app.pageReactionCreateIntent
import com.bookclub.app.app.pageReactionDeleteIntent
import com.bookclub.app.app.sessionRunCatching
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.product.reactions.APIClubBookPageReaction
import com.bookclub.app.core.product.reactions.APIUserBookPageReaction
import com.bookclub.app.core.product.catalog.CatalogBook
import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.core.product.clubs.ClubBook
import com.bookclub.app.core.product.clubs.ClubBookAudienceOption
import com.bookclub.app.core.product.clubs.ClubSnapshot
import com.bookclub.app.core.product.reactions.PageReactionAudienceUpdateRequest
import com.bookclub.app.core.product.reactions.PageReactionCreateRequest
import com.bookclub.app.core.product.reactions.PageReactionHideRequest
import com.bookclub.app.core.product.reactions.PageReactionMutationRequest
import com.bookclub.app.core.product.reactions.PageReactionTarget
import com.bookclub.app.core.product.reactions.PageReactionVisibility
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.core.product.userbook.UserBook
import com.bookclub.app.core.product.reactions.pageReactionAudienceAfterHidingFromClub
import com.bookclub.app.core.product.reactions.shouldCelebrateFirstReaction
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class PageReactionsController(
    private val store: SessionStore,
    private val productRepository: ProductRepository,
    private val copy: ProductCopy,
    private val mutationIntents: MutationIntentStore,
    helpers: SessionHelpers,
    feedHelpers: ReactionFeedHelpers,
) : SessionHelpers by helpers, ReactionFeedHelpers by feedHelpers {
    private val mutableState = store.mutableState
    private val viewModelScope = store.scope
    private var sessionGeneration: Long by store::sessionGeneration

    /** Publishes exactly one PageReaction, preserving the range and content union. */
    fun savePageReaction(request: PageReactionCreateRequest) {
        val current = mutableState.value
        if (current.session !is SessionState.Authenticated) return
        if (!request.target.isOwner && !request.target.isClub) return
        if (request.target.isOwner && request.target.userBookId in current.product.library.mutatingIds) return
        val ownerEntry = request.target.userBookId?.let { id ->
            current.product.library.entries.firstOrNull { it.id == id }
        }
        val ownerReactionFeedLoaded = request.target.userBookId?.let { id ->
            id in current.reactions.ownerRows &&
                id !in current.reactions.ownerLoadingIds &&
                id !in current.reactions.ownerErrors
        } == true
        val hasExistingOwnerReaction = ownerEntry?.noteAnnotations.orEmpty().any { it.reaction != null } ||
            request.target.userBookId?.let { id -> current.reactions.ownerRows[id].orEmpty().isNotEmpty() } == true
        val alreadyCelebrated = request.target.userBookId?.let { id ->
            id in current.reactions.firstReactionCelebratedUserBookIds
        } == true
        val celebrateFirstReaction = shouldCelebrateFirstReaction(
            hasPersonalBook = request.target.isOwner,
            ownerAnnotationsLoaded = ownerEntry?.userBook?.annotations != null,
            ownerPageReactionsLoaded = ownerReactionFeedLoaded,
            hasExistingReaction = hasExistingOwnerReaction,
            alreadyCelebrated = alreadyCelebrated,
        )
        val pageCount = ownerEntry?.pageCount ?: request.target.clubBookId?.let { clubBookId ->
            request.target.clubId?.let { clubId ->
                current.product.clubs.snapshots[clubId]?.books?.firstOrNull { it.id == clubBookId }?.book?.pageCount
            }
        } ?: 0
        if (!validPageReactionRange(request.bookPage, request.bookPageEnd, pageCount)) {
            request.target.userBookId?.let { id ->
                setLibraryError(id, copy.text("reactionsSaveFailed", current.language))
                showToast("reactionsSaveFailed")
            }
            return
        }
        val normalizedClubBookIds = request.clubBookIds.distinct().sorted()
        if (request.visibility == PageReactionVisibility.Club && normalizedClubBookIds.isEmpty()) return
        if (request.visibility != PageReactionVisibility.Club && normalizedClubBookIds.isNotEmpty()) return
        val intent = pageReactionCreateIntent(
            target = request.target.key,
            bookPage = request.bookPage,
            bookPageEnd = request.bookPageEnd,
            content = request.content,
            visibility = request.visibility.wireValue,
            clubBookIds = normalizedClubBookIds,
        )
        val mutationId = mutationIdOrNull(intent) ?: return
        setPageReactionMutation(request.target.key, active = true)
        request.target.userBookId?.let { setLibraryMutation(it, true) }
        viewModelScope.launch {
            sessionRunCatching {
                if (request.target.isOwner) {
                    productRepository.createUserBookPageReaction(
                        userBookId = request.target.userBookId!!,
                        bookPage = request.bookPage,
                        bookPageEnd = request.bookPageEnd,
                        content = request.content,
                        visibility = request.visibility,
                        clubBookIds = normalizedClubBookIds,
                        mutationId = mutationId,
                    ).let { PageReactionCreateResult.Owner(it) }
                } else {
                    productRepository.createClubBookPageReaction(
                        clubId = request.target.clubId!!,
                        clubBookId = request.target.clubBookId!!,
                        bookPage = request.bookPage,
                        bookPageEnd = request.bookPageEnd,
                        content = request.content,
                        visibility = request.visibility,
                        clubBookIds = normalizedClubBookIds,
                        mutationId = mutationId,
                    ).let { PageReactionCreateResult.Club(it) }
                }
            }.onSuccess { created ->
                mutationIntents.complete(intent)
                setPageReactionMutation(request.target.key, active = false)
                when (created) {
                    is PageReactionCreateResult.Owner -> {
                        val id = request.target.userBookId!!
                        mutableState.update { state ->
                            state.copy(
                                reactions = state.reactions.copy(
                                    ownerRows = state.reactions.ownerRows + (
                                        id to (state.reactions.ownerRows[id].orEmpty()
                                            .filterNot { it.reactionId == created.value.reactionId } + created.value)
                                    ),
                                    firstReactionCelebratedUserBookIds = if (celebrateFirstReaction) {
                                        state.reactions.firstReactionCelebratedUserBookIds + id
                                    } else {
                                        state.reactions.firstReactionCelebratedUserBookIds
                                    },
                                )
                            )
                        }
                        invalidateCachedClubPageReactionFeeds(created.value.reactionId)
                        loadUserBookReactions(id, force = true)
                        finishLibraryMutation(
                            id,
                            copy.text(
                                if (celebrateFirstReaction) "reactionsFirstSaved" else "reactionsSaved",
                                mutableState.value.language,
                            ),
                        )
                    }
                    is PageReactionCreateResult.Club -> {
                        loadClubBookReactions(request.target.clubId!!, request.target.clubBookId!!, force = true)
                        showToast("reactionsSaved")
                    }
                }
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                setPageReactionMutation(
                    request.target.key,
                    active = false,
                    error = copy.apiErrorMessage(
                        code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue,
                        language = mutableState.value.language,
                        fallback = copy.text("reactionsSaveFailed", mutableState.value.language),
                    ),
                )
                request.target.userBookId?.let { id ->
                    setLibraryError(id, error, "reactionsSaveFailed")
                    showToast("reactionsSaveFailed")
                }
            }
        }
    }

    fun deletePageReaction(request: PageReactionMutationRequest) {
        val current = mutableState.value
        if (current.session !is SessionState.Authenticated) return
        val ownerId = request.target.userBookId
        if (ownerId != null && ownerId in current.product.library.mutatingIds) return
        val intent = pageReactionDeleteIntent(request.target.key, request.bookPage, request.reactionId)
        val mutationId = mutationIdOrNull(intent) ?: return
        setPageReactionMutation(request.target.key, active = true)
        ownerId?.let { setLibraryMutation(it, true) }
        viewModelScope.launch {
            sessionRunCatching {
                if (request.target.isOwner) {
                    productRepository.deleteUserBookPageReaction(
                        userBookId = request.target.userBookId!!,
                        bookPage = request.bookPage,
                        reactionId = request.reactionId,
                        mutationId = mutationId,
                    )
                } else {
                    productRepository.deleteClubBookPageReaction(
                        clubId = request.target.clubId!!,
                        clubBookId = request.target.clubBookId!!,
                        bookPage = request.bookPage,
                        reactionId = request.reactionId,
                        mutationId = mutationId,
                    )
                }
            }.onSuccess {
                mutationIntents.complete(intent)
                setPageReactionMutation(request.target.key, active = false)
                mutableState.update { state ->
                    state.copy(
                        reactions = if (request.target.isOwner) {
                            state.reactions.copy(
                                ownerRows = state.reactions.ownerRows + (
                                    ownerId!! to state.reactions.ownerRows[ownerId].orEmpty()
                                        .filterNot { it.reactionId == request.reactionId }
                                )
                            )
                        } else {
                            state.reactions.copy(
                                clubRows = state.reactions.clubRows + (
                                    request.target.key to state.reactions.clubRows[request.target.key].orEmpty()
                                        .filterNot { it.reactionId == request.reactionId }
                                )
                            )
                        }
                    )
                }
                if (request.target.isOwner) {
                    invalidateCachedClubPageReactionFeeds(request.reactionId)
                    loadUserBookReactions(request.target.userBookId!!, force = true)
                } else {
                    loadClubBookReactions(request.target.clubId!!, request.target.clubBookId!!, force = true)
                }
                ownerId?.let { finishLibraryMutation(it, copy.text("reactionsDeleted", mutableState.value.language)) }
                    ?: showToast("reactionsDeleted")
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                setPageReactionMutation(
                    request.target.key,
                    active = false,
                    error = copy.apiErrorMessage(
                        code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue,
                        language = mutableState.value.language,
                        fallback = copy.text("reactionsDeleteFailed", mutableState.value.language),
                    ),
                )
                ownerId?.let {
                    setLibraryError(it, error, "reactionsDeleteFailed")
                    showToast("reactionsDeleteFailed")
                }
            }
        }
    }

    /**
     * Hides the viewer's reaction from one ClubBook. Club projections intentionally omit the
     * owner's audience IDs, so this resolves the matching personal UserBook and owner feed before
     * deriving the one audience update. Missing identity, owner data, or eligible targets fails
     * closed rather than guessing a destructive mutation.
     */
    fun hidePageReactionFromClub(request: PageReactionHideRequest) {
        val current = mutableState.value
        if (current.session !is SessionState.Authenticated || !request.target.isClub) return
        val clubId = request.target.clubId ?: return
        val clubBookId = request.target.clubBookId ?: return
        if (request.target.key in current.reactions.mutatingKeys) return

        val intentKey = request.target.key
        setPageReactionMutation(intentKey, active = true)
        var resolvedOwnerUserBookId: String? = null
        var resolvedIntent: MutationIntent? = null
        val capturedSessionGeneration = sessionGeneration
        viewModelScope.launch {
            sessionRunCatching {
                val initial = mutableState.value
                val snapshot = initial.product.clubs.snapshots[clubId] ?: productRepository
                    .getClubSnapshot(clubId)
                    .also { fetched ->
                        mutableState.update { state ->
                            if (capturedSessionGeneration != sessionGeneration) return@update state
                            state.copy(
                                product = state.product.copy(
                                    clubs = state.product.clubs.copy(
                                        snapshots = state.product.clubs.snapshots + (clubId to fetched),
                                    )
                                )
                            )
                        }
                    }
                val clubBook = snapshot.books.firstOrNull { it.id == clubBookId }
                    ?: error("PageReaction ClubBook is unavailable")
                var owner = initial.product.library.entries.firstOrNull {
                    catalogBooksMatch(it.book, clubBook.book)
                }?.userBook
                if (owner == null) {
                    owner = productRepository.listUserBooks().firstOrNull {
                        catalogBooksMatch(it.book, clubBook.book)
                    }
                }
                val ownerUserBook = owner ?: error("PageReaction owner UserBook is unavailable")
                resolvedOwnerUserBookId = ownerUserBook.id

                // Always fetch the owner projection for this destructive action. The Club row's
                // visibility is a public projection and cannot establish the real audience.
                val ownerRows = productRepository.listUserBookPageReactions(ownerUserBook.id)
                val ownedReaction = ownerRows.firstOrNull {
                    it.reactionId == request.reactionId && it.bookPage == request.bookPage
                } ?: error("PageReaction owner projection is unavailable")
                val audienceOptions = resolvePageReactionAudienceOptions(
                    book = ownerUserBook.book,
                    capturedSessionGeneration = capturedSessionGeneration,
                )
                val audience = pageReactionAudienceAfterHidingFromClub(
                    reaction = ownedReaction,
                    clubBookId = clubBookId,
                    eligibleClubBookIds = audienceOptions.map(ClubBookAudienceOption::clubBookId),
                ) ?: error("PageReaction audience cannot hide this ClubBook")
                val mutationIntent = pageReactionAudienceIntent(
                    target = PageReactionTarget(userBookId = ownerUserBook.id).key,
                    bookPage = ownedReaction.bookPage,
                    reactionId = ownedReaction.reactionId,
                    visibility = audience.first.wireValue,
                    clubBookIds = audience.second,
                )
                resolvedIntent = mutationIntent
                val mutationId = mutationIdOrNull(mutationIntent)
                    ?: error("PageReaction mutation needs reconciliation")
                setLibraryMutation(ownerUserBook.id, true)
                val resolution = PageReactionHideResolution(
                    ownerUserBookId = ownerUserBook.id,
                    ownerRows = ownerRows,
                    intent = mutationIntent,
                    mutationId = mutationId,
                    visibility = audience.first,
                    clubBookIds = audience.second,
                )
                if (capturedSessionGeneration != sessionGeneration) {
                    null
                } else {
                    val updated = productRepository.updateUserBookPageReactionAudience(
                        userBookId = resolution.ownerUserBookId,
                        bookPage = request.bookPage,
                        reactionId = request.reactionId,
                        visibility = resolution.visibility,
                        clubBookIds = resolution.clubBookIds,
                        mutationId = resolution.mutationId,
                    )
                    if (capturedSessionGeneration == sessionGeneration) resolution to updated else null
                }
            }.onSuccess { resolution ->
                val (hideResolution, updated) = resolution ?: return@onSuccess
                mutationIntents.complete(hideResolution.intent)
                resolvedIntent = null
                setPageReactionMutation(intentKey, active = false)
                mutableState.update { state ->
                    val currentOwnerRows = state.reactions.ownerRows[hideResolution.ownerUserBookId]
                    val ownerRows = (currentOwnerRows ?: hideResolution.ownerRows)
                        .filterNot { it.reactionId == updated.reactionId } + updated
                    state.copy(
                        reactions = state.reactions.copy(
                            ownerRows = state.reactions.ownerRows + (
                                hideResolution.ownerUserBookId to ownerRows
                            )
                        )
                    )
                }
                invalidateCachedClubPageReactionFeeds(updated.reactionId)
                loadUserBookReactions(hideResolution.ownerUserBookId, force = true)
                finishLibraryMutation(
                    hideResolution.ownerUserBookId,
                    copy.text("reactionsHidden", mutableState.value.language),
                )
            }.onFailure { error ->
                resolvedIntent?.let { mutationIntents.fail(it, error) }
                setPageReactionMutation(
                    intentKey,
                    active = false,
                    error = copy.apiErrorMessage(
                        code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)
                            ?.code?.rawValue,
                        language = mutableState.value.language,
                        fallback = copy.text("reactionsHideFailed", mutableState.value.language),
                    ),
                )
                resolvedOwnerUserBookId?.let { ownerId ->
                    setLibraryError(ownerId, error, "reactionsHideFailed")
                }
                showToast("reactionsHideFailed")
            }
        }
    }

    fun updatePageReactionAudience(request: PageReactionAudienceUpdateRequest) {
        val ownerId = request.target.userBookId
        val current = mutableState.value
        if (current.session !is SessionState.Authenticated || ownerId == null) return
        if (ownerId in current.product.library.mutatingIds) return
        val normalizedClubBookIds = request.clubBookIds.distinct().sorted()
        if (request.visibility == PageReactionVisibility.Club && normalizedClubBookIds.isEmpty()) return
        if (request.visibility != PageReactionVisibility.Club && normalizedClubBookIds.isNotEmpty()) return
        val intent = pageReactionAudienceIntent(
            target = request.target.key,
            bookPage = request.bookPage,
            reactionId = request.reactionId,
            visibility = request.visibility.wireValue,
            clubBookIds = normalizedClubBookIds,
        )
        val mutationId = mutationIdOrNull(intent) ?: return
        setPageReactionMutation(request.target.key, active = true)
        setLibraryMutation(ownerId, true)
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.updateUserBookPageReactionAudience(
                    userBookId = ownerId,
                    bookPage = request.bookPage,
                    reactionId = request.reactionId,
                    visibility = request.visibility,
                    clubBookIds = normalizedClubBookIds,
                    mutationId = mutationId,
                )
            }.onSuccess { updated ->
                mutationIntents.complete(intent)
                setPageReactionMutation(request.target.key, active = false)
                mutableState.update { state ->
                    state.copy(
                        reactions = state.reactions.copy(
                            ownerRows = state.reactions.ownerRows + (
                                ownerId to (state.reactions.ownerRows[ownerId].orEmpty()
                                    .filterNot { it.reactionId == updated.reactionId } + updated)
                            )
                        )
                    )
                }
                invalidateCachedClubPageReactionFeeds(updated.reactionId)
                loadUserBookReactions(ownerId, force = true)
                finishLibraryMutation(ownerId, copy.text("reactionsPrivacySaved", mutableState.value.language))
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                setPageReactionMutation(
                    request.target.key,
                    active = false,
                    error = copy.apiErrorMessage(
                        code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue,
                        language = mutableState.value.language,
                        fallback = copy.text("reactionsPrivacySaveFailed", mutableState.value.language),
                    ),
                )
                setLibraryError(ownerId, error, "reactionsPrivacySaveFailed")
                showToast("reactionsPrivacySaveFailed")
            }
        }
    }

    private data class PageReactionHideResolution(
        val ownerUserBookId: String,
        val ownerRows: List<APIUserBookPageReaction>,
        val intent: MutationIntent,
        val mutationId: String,
        val visibility: PageReactionVisibility,
        val clubBookIds: List<String>,
    )

    private suspend fun resolvePageReactionAudienceOptions(
        book: CatalogBook,
        capturedSessionGeneration: Long,
    ): List<ClubBookAudienceOption> {
        if (capturedSessionGeneration != sessionGeneration) return emptyList()
        val current = mutableState.value
        val summaries = current.product.clubs.summaries.values.toList()
        val cachedSnapshots = current.product.clubs.snapshots
        val fetchedSnapshots = mutableMapOf<String, com.bookclub.app.core.product.clubs.ClubSnapshot>()
        val found = mutableListOf<ClubBookAudienceOption>()
        for (summary in summaries) {
            val club = summary.club
            if (club.isRestricted || !club.isOpen || club.viewerMembership?.state != "active") continue
            val matchesSummary = summary.bookConnections.any { connection ->
                connection.bookId == book.id || (
                    connection.externalId?.isNotBlank() == true &&
                        connection.externalId == book.externalId
                    )
            }
            if (!matchesSummary) continue
            val snapshot = cachedSnapshots[club.id] ?: runCatching {
                productRepository.getClubSnapshot(club.id)
            }.getOrNull()?.also { fetchedSnapshots[club.id] = it } ?: continue
            val target = snapshot.books.firstOrNull { clubBook ->
                clubBook.state == "available" && catalogBooksMatch(clubBook.book, book)
            } ?: continue
            found += ClubBookAudienceOption(
                clubId = club.id,
                clubName = club.name,
                clubBookId = target.id,
                bookId = target.book.id,
            )
        }
        if (fetchedSnapshots.isNotEmpty()) {
            mutableState.update { state ->
                if (capturedSessionGeneration != sessionGeneration) return@update state
                state.copy(
                    product = state.product.copy(
                        clubs = state.product.clubs.copy(
                            snapshots = state.product.clubs.snapshots + fetchedSnapshots,
                        )
                    )
                )
            }
        }
        return found.distinctBy(ClubBookAudienceOption::clubBookId).sortedBy { it.clubName.lowercase() }
    }

    private fun catalogBooksMatch(first: CatalogBook, second: CatalogBook): Boolean =
        first.source.equals(second.source, ignoreCase = true) && (
            first.id == second.id || (
                !first.externalId.isNullOrBlank() && first.externalId == second.externalId
            )
        )

    private sealed interface PageReactionCreateResult {
        data class Owner(val value: APIUserBookPageReaction) : PageReactionCreateResult
        data class Club(val value: APIClubBookPageReaction) : PageReactionCreateResult
    }

    private fun validPageReactionRange(start: Int, end: Int?, pageCount: Int): Boolean {
        if (start <= 0 || (pageCount > 0 && start > pageCount)) return false
        return end == null || (end >= start && (pageCount <= 0 || end <= pageCount))
    }

    private fun setPageReactionMutation(key: String, active: Boolean, error: String? = null) {
        mutableState.update { state ->
            state.copy(
                reactions = state.reactions.copy(
                    mutatingKeys = if (active) state.reactions.mutatingKeys + key
                    else state.reactions.mutatingKeys - key,
                    mutationErrors = if (error == null) state.reactions.mutationErrors - key
                    else state.reactions.mutationErrors + (key to error),
                )
            )
        }
    }
}
