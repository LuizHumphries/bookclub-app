package com.bookclub.app.feature.userbook.state

import com.bookclub.app.feature.userbook.models.APIUserBook
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.bookclub.app.app.*
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.userbook.*
import com.bookclub.app.core.copy.plannedYearFailed
import com.bookclub.app.feature.library.LibraryHost
import com.bookclub.app.feature.library.models.LibraryBook
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class UserBookController(
    private val store: SessionStore,
    private val productRepository: ProductRepository,
    private val copy: ProductCopy,
    private val mutationIntents: MutationIntentStore,
    helpers: SessionHelpers,
    host: LibraryHost,
) : SessionHelpers by helpers, LibraryHost by host {
    private val mutableState = store.mutableState
    private val viewModelScope = store.scope
    private var sessionGeneration: Long by store::sessionGeneration

    internal fun hydrateUserBook(userBookId: String, allowWhenNotVisible: Boolean = false) {
        val currentState = mutableState.value
        val reader = (currentState.session as? SessionState.Authenticated)?.user?.id ?: return
        val original = currentState.product.library.entries.firstOrNull { it.id == userBookId }
            ?.userBook ?: return
        if (original.annotations != null || userBookId in currentState.product.library.notesLoadingIds) return
        val capturedSessionGeneration = sessionGeneration
        mutableState.update { current ->
            current.copy(product = current.product.copy(library = current.product.library.copy(
                notesLoadingIds = current.product.library.notesLoadingIds + userBookId,
                entries = current.product.library.entries.map { entry ->
                    if (entry.id == userBookId) entry.copy(notesLoadFailed = false) else entry
                },
            )))
        }
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.listUserBookAnnotations(userBookId)
            }
                .onSuccess { annotations ->
                    mutableState.update { current ->
                        val entry = current.product.library.entries.firstOrNull { it.id == userBookId }
                        if (capturedSessionGeneration != sessionGeneration ||
                            (current.session as? SessionState.Authenticated)?.user?.id != reader ||
                            (!allowWhenNotVisible && !current.isShowingUserBook(userBookId)) ||
                                entry?.userBook?.annotations != original.annotations) {
                            return@update current
                        }
                        current.copy(product = current.product.copy(library = current.product.library.copy(
                            notesLoadingIds = current.product.library.notesLoadingIds - userBookId,
                            entries = current.product.library.entries.map { row ->
                                if (row.id == userBookId) {
                                    row.copy(
                                        userBook = row.userBook.copy(
                                            annotations = annotations,
                                            notes = annotations.noteTexts(),
                                        ),
                                        notesLoadFailed = false,
                                    )
                                } else row
                            }
                        )))
                    }
                }
                .onFailure {
                    mutableState.update { current ->
                        val entry = current.product.library.entries.firstOrNull { it.id == userBookId }
                        if (capturedSessionGeneration != sessionGeneration ||
                            (current.session as? SessionState.Authenticated)?.user?.id != reader ||
                            (!allowWhenNotVisible && !current.isShowingUserBook(userBookId)) || entry?.userBook != original) return@update current
                        current.copy(product = current.product.copy(library = current.product.library.copy(
                            notesLoadingIds = current.product.library.notesLoadingIds - userBookId,
                            entries = current.product.library.entries.map { entry ->
                                if (entry.id == userBookId) entry.copy(notesLoadFailed = true) else entry
                            }
                        )))
                    }
                }
        }
    }

    /** Hydrates annotations before a ClubVault note editor is presented. */
    fun loadUserBookAnnotations(userBookId: String, force: Boolean = false) {
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId } ?: return
        if (!force && entry.userBook.annotations != null) return
        hydrateUserBook(userBookId, allowWhenNotVisible = true)
    }

    /** Loads concrete ClubBook targets for the personal note audience checklist. */
    fun loadAnnotationAudienceOptions(userBookId: String, force: Boolean = false) {
        val current = mutableState.value
        val entry = current.product.library.entries.firstOrNull { it.id == userBookId } ?: return
        if (current.product.clubs.isLoadingList && current.product.clubs.summaries.isEmpty()) return
        if (!force && userBookId in current.product.library.annotationAudienceLoadingIds) return
        if (!force && current.product.library.annotationAudienceOptions.containsKey(userBookId)) return

        val generation = (annotationAudienceLoadGenerations[userBookId] ?: 0L) + 1L
        annotationAudienceLoadGenerations[userBookId] = generation
        val capturedSessionGeneration = sessionGeneration
        mutableState.update { state ->
            state.copy(
                product = state.product.copy(
                    library = state.product.library.copy(
                        annotationAudienceLoadingIds = state.product.library.annotationAudienceLoadingIds + userBookId,
                    )
                )
            )
        }

        viewModelScope.launch {
            val summaries = mutableState.value.product.clubs.summaries.values.toList()
            val cachedSnapshots = mutableState.value.product.clubs.snapshots
            val found = mutableListOf<ClubBookAudienceOption>()
            val fetchedSnapshots = mutableMapOf<String, com.bookclub.app.core.product.clubs.ClubSnapshot>()
            var hadFailure = false

            for (summary in summaries) {
                val club = summary.club
                if (club.isRestricted || !club.isOpen || club.viewerMembership?.state != "active") continue
                val matchesSummary = summary.bookConnections.any { connection ->
                    connection.bookId == entry.book.id ||
                        (connection.externalId?.isNotBlank() == true &&
                            connection.externalId == entry.book.externalId)
                }
                if (!matchesSummary) continue

                val snapshot = cachedSnapshots[club.id] ?: runCatching {
                    productRepository.getClubSnapshot(club.id)
                }.onFailure { hadFailure = true }
                    .getOrNull()
                    ?.also { fetchedSnapshots[club.id] = it }
                    ?: continue
                val target = snapshot.books.firstOrNull { clubBook ->
                    clubBook.state == "available" &&
                        (clubBook.book.id == entry.book.id ||
                            (clubBook.book.source == entry.book.source &&
                                clubBook.book.externalId?.isNotBlank() == true &&
                                clubBook.book.externalId == entry.book.externalId))
                } ?: continue
                found += ClubBookAudienceOption(
                    clubId = club.id,
                    clubName = club.name,
                    clubBookId = target.id,
                    bookId = target.book.id,
                )
            }

            mutableState.update { state ->
                if (capturedSessionGeneration != sessionGeneration ||
                    annotationAudienceLoadGenerations[userBookId] != generation
                ) return@update state
                state.copy(
                    product = state.product.copy(
                        library = state.product.library.copy(
                            annotationAudienceOptions = state.product.library.annotationAudienceOptions +
                                (userBookId to found.sortedBy { it.clubName.lowercase() }),
                            annotationAudienceLoadingIds = state.product.library.annotationAudienceLoadingIds - userBookId,
                        ),
                        clubs = state.product.clubs.copy(
                            snapshots = state.product.clubs.snapshots + fetchedSnapshots,
                        ),
                    ),
                    reactions = state.reactions.copy(
                        audienceOptionsLoadedIds = state.reactions.audienceOptionsLoadedIds + userBookId,
                        audienceOptionsErrors = if (hadFailure) {
                            state.reactions.audienceOptionsErrors + (
                                userBookId to copy.text("reactionsLoadFailed", state.language)
                            )
                        } else {
                            state.reactions.audienceOptionsErrors - userBookId
                        },
                    ),
                )
            }
        }
    }

    private val annotationAudienceLoadGenerations = mutableMapOf<String, Long>()

    /** Clears a stale inline error before reopening the reaction composer. */
    fun clearBookOperationError(userBookId: String) {
        mutableState.update { current ->
            val library = current.product.library
            if (userBookId !in library.operationErrors) return@update current
            current.copy(
                product = current.product.copy(
                    library = library.copy(operationErrors = library.operationErrors - userBookId),
                ),
            )
        }
    }

    fun setBookRating(userBookId: String, rating: Double?) {
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        val intent = userBookRatingIntent(userBookId, rating)
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.updateUserBook(
                    id = userBookId,
                    rating = rating,
                    includeRating = true,
                    mutationId = mutationId,
                )
            }.onSuccess {
                mutationIntents.complete(intent)
                applyUserBook(it)
                finishLibraryMutation(userBookId, copy.text("savedToast", mutableState.value.language))
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                setLibraryError(userBookId, error, "bookUpdateFailed")
            }
        }
    }

    fun setBookPlannedYear(userBookId: String, plannedYear: Int?) {
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId } ?: return
        val currentYear = mutableState.value.product.streak.today.year
        if (!entry.isWantToRead || plannedYear != null && plannedYear !in currentYear..(currentYear + 10)) return
        if (entry.userBook.plannedYear == plannedYear) return
        viewModelScope.launch {
            sessionRunCatching { setPlannedYear(plannedYear, userBookId) }.onSuccess {
                if (it != null) showToast("savedToast")
            }
        }
    }

    suspend fun setPlannedYear(year: Int?, forID: String): LibraryBook? = viewModelScope.async {
        if (forID in mutableState.value.product.library.mutatingIds) return@async null
        val intent = userBookPlannedYearIntent(forID, year)
        val mutationId = mutationIdOrNull(intent) ?: return@async null
        setLibraryMutation(forID, true)

        val updated = sessionRunCatching {
            productRepository.updateUserBook(
                id = forID,
                plannedYear = year,
                includePlannedYear = true,
                mutationId = mutationId,
            )
        }.getOrElse { error ->
            mutationIntents.fail(intent, error)
            setLibraryError(forID, copy.plannedYearFailed(mutableState.value.language))
            throw error
        }

        mutationIntents.complete(intent)
        applyUserBook(updated)
        finishLibraryMutation(forID, null)
        mutableState.value.product.library.entries.firstOrNull { it.id == forID }
    }.await()

    private fun applyUserBook(userBook: APIUserBook) {
        mutableState.update { current ->
            val entries = current.product.library.entries.map { entry ->
                if (entry.id == userBook.id) {
                    entry.copy(
                        userBook = userBook.copy(
                            annotations = userBook.annotations ?: entry.userBook.annotations,
                            notes = userBook.notes ?: entry.userBook.notes,
                        ),
                        notesLoadFailed = false,
                    )
                } else entry
            }
            current.copy(
                product = current.product.copy(
                    library = current.product.library.copy(entries = entries)
                )
            )
        }
    }
}
