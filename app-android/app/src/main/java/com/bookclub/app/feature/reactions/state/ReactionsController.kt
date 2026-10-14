package com.bookclub.app.feature.reactions.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.bookclub.app.app.SessionHelpers
import com.bookclub.app.app.SessionState
import com.bookclub.app.app.SessionStore
import com.bookclub.app.app.sessionRunCatching
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.core.product.clubs.ClubBook
import com.bookclub.app.core.product.reactions.APIClubBookPageReaction
import com.bookclub.app.core.product.reactions.APIUserBookPageReaction
import com.bookclub.app.core.product.reactions.PageReactionMediaRequest
import com.bookclub.app.feature.reactions.models.PAGE_REACTION_MAX_MEDIA_BYTES
import com.bookclub.app.feature.reactions.models.loadPageReactionMedia
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class ReactionsController(
    private val store: SessionStore,
    private val productRepository: ProductRepository,
    helpers: SessionHelpers,
) : SessionHelpers by helpers {
    private val mutableState = store.mutableState
    private val viewModelScope = store.scope
    private var sessionGeneration: Long by store::sessionGeneration

    val userBookReactionLoadGenerations = mutableMapOf<String, Long>()
    val clubBookReactionLoadGenerations = mutableMapOf<String, Long>()
    val userBookReactionJobs = mutableMapOf<String, Job>()
    val clubBookReactionJobs = mutableMapOf<String, Job>()

    /** Loads the book-wide owner PageReaction projection without requesting media bytes. */
    fun loadUserBookReactions(userBookId: String, force: Boolean = false) {
        if (mutableState.value.session !is SessionState.Authenticated) return
        val current = mutableState.value.reactions
        if (!force && userBookId in current.ownerLoadingIds) return
        if (!force && current.ownerRows.containsKey(userBookId)) return
        val generation = (userBookReactionLoadGenerations[userBookId] ?: 0L) + 1L
        userBookReactionLoadGenerations[userBookId] = generation
        val capturedSessionGeneration = sessionGeneration
        if (force) userBookReactionJobs[userBookId]?.cancel()
        mutableState.update { state ->
            state.copy(
                reactions = state.reactions.copy(
                    ownerLoadingIds = state.reactions.ownerLoadingIds + userBookId,
                    ownerErrors = state.reactions.ownerErrors - userBookId,
                )
            )
        }
        val job = viewModelScope.launch {
            sessionRunCatching { productRepository.listUserBookPageReactions(userBookId) }
                .onSuccess { rows ->
                    mutableState.update { state ->
                        if (capturedSessionGeneration != sessionGeneration ||
                            userBookReactionLoadGenerations[userBookId] != generation
                        ) return@update state
                        state.copy(
                            reactions = state.reactions.copy(
                                ownerRows = state.reactions.ownerRows + (userBookId to rows.distinctBy(APIUserBookPageReaction::reactionId)),
                                ownerLoadingIds = state.reactions.ownerLoadingIds - userBookId,
                                ownerErrors = state.reactions.ownerErrors - userBookId,
                            )
                        )
                    }
                }
                .onFailure { error ->
                    mutableState.update { state ->
                        if (capturedSessionGeneration != sessionGeneration ||
                            userBookReactionLoadGenerations[userBookId] != generation
                        ) return@update state
                        state.copy(
                            reactions = state.reactions.copy(
                                ownerLoadingIds = state.reactions.ownerLoadingIds - userBookId,
                                ownerErrors = state.reactions.ownerErrors + (
                                    userBookId to clubError(error, state.language, "reactionsLoadFailed")
                                ),
                            )
                        )
                    }
                }
        }
        userBookReactionJobs[userBookId] = job
        job.invokeOnCompletion {
            if (userBookReactionJobs[userBookId] === job) userBookReactionJobs.remove(userBookId)
        }
    }

    /** Loads the book-wide ClubBook PageReaction projection without requesting media bytes. */
    fun loadClubBookReactions(clubId: String, clubBookId: String, force: Boolean = false) {
        if (mutableState.value.session !is SessionState.Authenticated) return
        val key = "$clubId:$clubBookId"
        val current = mutableState.value.reactions
        if (!force && key in current.clubLoadingKeys) return
        if (!force && current.clubRows.containsKey(key)) return
        val generation = (clubBookReactionLoadGenerations[key] ?: 0L) + 1L
        clubBookReactionLoadGenerations[key] = generation
        val capturedSessionGeneration = sessionGeneration
        if (force) clubBookReactionJobs[key]?.cancel()
        mutableState.update { state ->
            state.copy(
                reactions = state.reactions.copy(
                    clubLoadingKeys = state.reactions.clubLoadingKeys + key,
                    clubErrors = state.reactions.clubErrors - key,
                )
            )
        }
        val job = viewModelScope.launch {
            sessionRunCatching { productRepository.listClubBookPageReactions(clubId, clubBookId) }
                .onSuccess { rows ->
                    mutableState.update { state ->
                        if (capturedSessionGeneration != sessionGeneration ||
                            clubBookReactionLoadGenerations[key] != generation
                        ) return@update state
                        state.copy(
                            reactions = state.reactions.copy(
                                clubRows = state.reactions.clubRows + (
                                    key to rows.distinctBy(APIClubBookPageReaction::reactionId)
                                ),
                                clubLoadingKeys = state.reactions.clubLoadingKeys - key,
                                clubErrors = state.reactions.clubErrors - key,
                            )
                        )
                    }
                }
                .onFailure { error ->
                    mutableState.update { state ->
                        if (capturedSessionGeneration != sessionGeneration ||
                            clubBookReactionLoadGenerations[key] != generation
                        ) return@update state
                        state.copy(
                            reactions = state.reactions.copy(
                                clubLoadingKeys = state.reactions.clubLoadingKeys - key,
                                clubErrors = state.reactions.clubErrors + (
                                    key to clubError(error, state.language, "reactionsLoadFailed")
                                ),
                            )
                        )
                    }
                }
        }
        clubBookReactionJobs[key] = job
        job.invokeOnCompletion {
            if (clubBookReactionJobs[key] === job) clubBookReactionJobs.remove(key)
        }
    }

    /**
     * Invalidates every cached Club projection after an owner mutation. The public Club DTO does
     * not carry the owner's audience, so keeping any cached row past an accepted delete or Hide
     * would make a later Club-tab visit able to resurrect private content. Rows stay visible while
     * the authoritative refresh is pending; a known reaction ID is removed immediately.
     */
    internal fun invalidateCachedClubPageReactionFeeds(reactionId: String? = null) {
        val cachedKeys = (
            clubBookReactionLoadGenerations.keys +
                clubBookReactionJobs.keys +
                mutableState.value.reactions.clubRows.keys
            ).toSet()
        if (cachedKeys.isEmpty()) return

        cachedKeys.forEach { key ->
            clubBookReactionJobs[key]?.cancel()
            clubBookReactionLoadGenerations[key] = (clubBookReactionLoadGenerations[key] ?: 0L) + 1L
        }
        mutableState.update { state ->
            val filteredRows = if (reactionId == null) {
                state.reactions.clubRows
            } else {
                state.reactions.clubRows.mapValues { (_, rows) ->
                    rows.filterNot { it.reactionId == reactionId }
                }
            }
            state.copy(reactions = state.reactions.copy(clubRows = filteredRows))
        }
        cachedKeys.forEach { key ->
            val separator = key.indexOf(':')
            if (separator > 0 && separator < key.lastIndex) {
                loadClubBookReactions(
                    clubId = key.substring(0, separator),
                    clubBookId = key.substring(separator + 1),
                    force = true,
                )
            }
        }
    }

    /** Loads protected PageReaction media using the immutable range start and current session. */
    suspend fun loadPageReactionMedia(request: PageReactionMediaRequest): ByteArray? {
        if (mutableState.value.session !is SessionState.Authenticated) return null
        if (!request.target.isOwner && !request.target.isClub) return null
        val capturedSessionGeneration = sessionGeneration
        val response = if (request.target.isOwner) {
            productRepository.getUserBookPageReactionMedia(
                userBookId = request.target.userBookId!!,
                bookPage = request.bookPage,
                reactionId = request.reactionId,
            )
        } else {
            productRepository.getClubBookPageReactionMedia(
                clubId = request.target.clubId!!,
                clubBookId = request.target.clubBookId!!,
                bookPage = request.bookPage,
                reactionId = request.reactionId,
            )
        }
        if (capturedSessionGeneration != sessionGeneration) return null
        return response.bytes.takeIf { it.isNotEmpty() && it.size <= PAGE_REACTION_MAX_MEDIA_BYTES }
    }

    private companion object {
        const val PAGE_REACTION_MAX_MEDIA_BYTES = 1_000_000
    }
}
