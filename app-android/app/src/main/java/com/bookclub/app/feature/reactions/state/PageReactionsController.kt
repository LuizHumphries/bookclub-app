package com.bookclub.app.feature.reactions.state

import com.bookclub.app.app.MutationIntentStore
import com.bookclub.app.app.ReactionFeedHelpers
import com.bookclub.app.app.SessionHelpers
import com.bookclub.app.app.SessionState
import com.bookclub.app.app.SessionStore
import com.bookclub.app.app.pageReactionCreateIntent
import com.bookclub.app.app.pageReactionDeleteIntent
import com.bookclub.app.app.sessionRunCatching
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.core.product.reactions.APIClubBookPageReaction
import com.bookclub.app.core.product.reactions.APIUserBookPageReaction
import com.bookclub.app.core.product.reactions.PageReactionCreateRequest
import com.bookclub.app.core.product.reactions.PageReactionMutationRequest
import com.bookclub.app.core.product.reactions.PageReactionVisibility
import com.bookclub.app.core.product.reactions.shouldCelebrateFirstReaction
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Publishes and deletes PageReactions. */
internal class PageReactionsController(
    store: SessionStore,
    private val productRepository: ProductRepository,
    private val copy: ProductCopy,
    private val mutationIntents: MutationIntentStore,
    private val mutationWriter: PageReactionMutationWriter,
    helpers: SessionHelpers,
    feedHelpers: ReactionFeedHelpers,
) : SessionHelpers by helpers, ReactionFeedHelpers by feedHelpers {
    private val mutableState = store.mutableState
    private val viewModelScope = store.scope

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
        mutationWriter.setPageReactionMutation(request.target.key, active = true)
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
                mutationWriter.setPageReactionMutation(request.target.key, active = false)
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
                mutationWriter.setPageReactionMutation(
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

    private sealed interface PageReactionCreateResult {
        data class Owner(val value: APIUserBookPageReaction) : PageReactionCreateResult
        data class Club(val value: APIClubBookPageReaction) : PageReactionCreateResult
    }

    private fun validPageReactionRange(start: Int, end: Int?, pageCount: Int): Boolean {
        if (start <= 0 || (pageCount > 0 && start > pageCount)) return false
        return end == null || (end >= start && (pageCount <= 0 || end <= pageCount))
    }

    fun deletePageReaction(request: PageReactionMutationRequest) {
        val current = mutableState.value
        if (current.session !is SessionState.Authenticated) return
        val ownerId = request.target.userBookId
        if (ownerId != null && ownerId in current.product.library.mutatingIds) return
        val intent = pageReactionDeleteIntent(request.target.key, request.bookPage, request.reactionId)
        val mutationId = mutationIdOrNull(intent) ?: return
        mutationWriter.setPageReactionMutation(request.target.key, active = true)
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
                mutationWriter.setPageReactionMutation(request.target.key, active = false)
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
                mutationWriter.setPageReactionMutation(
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
}
