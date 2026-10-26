package com.bookclub.app.feature.clubs.state

import com.bookclub.app.app.*
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.feature.search.models.BookSearchItem
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.userbook.*
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.bookclub.app.feature.clubs.state.ClubReadingsHost

internal class ClubReadingsController(
    private val store: SessionStore,
    private val productRepository: ProductRepository,
    private val copy: ProductCopy,
    private val mutationIntents: MutationIntentStore,
    helpers: SessionHelpers,
    host: ClubReadingsHost,
) : SessionHelpers by helpers, ClubReadingsHost by host {
    private val mutableState = store.mutableState
    private val viewModelScope = store.scope

    internal fun markClubBookPastRead(clubId: String, clubBookId: String, pastReadAt: String?) {
        mutableState.update { current ->
            val snapshot = current.product.clubs.snapshots[clubId] ?: return@update current
            val book = snapshot.books.firstOrNull { it.id == clubBookId } ?: return@update current
            current.copy(
                product = current.product.copy(
                    clubs = current.product.clubs.copy(
                        snapshots = current.product.clubs.snapshots + (
                            clubId to snapshot.copy(
                                books = snapshot.books.map {
                                    if (it.id == book.id) it.copy(
                                        state = "past_read",
                                        pastReadAt = pastReadAt,
                                        shelfGraceEndsAt = null,
                                    ) else it
                                },
                            )
                        ),
                    ),
                ),
            )
        }
    }

    fun selectPendingClubReading(clubId: String, readingId: String, selection: String, readingRecordId: String?) {
        if (mutableState.value.product.clubs.isMutating) return
        val intent = clubReadingCreateIntent(clubId, readingId, selection, readingRecordId)
        val mutationId = mutationIdOrNull(intent) ?: return
        updateClubsState {
            it.copy(isMutating = true, sharedReadingErrors = it.sharedReadingErrors - clubId)
        }
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.selectPendingClubReading(
                    clubId,
                    readingId,
                    selection,
                    readingRecordId,
                    mutationId,
                )
            }.onSuccess { updated ->
                mutationIntents.complete(intent)
                updateClubsState { state -> state.copy(isMutating = false) }
                // The selection response is authoritative immediately. Install it in
                // every cached projection before starting the forced refresh so the
                // selected reader can continue while those requests run.
                installReturnedClubReading(clubId, readingId, updated)
                loadSharedReadingRounds(clubId, force = true)
                loadClub(clubId, force = true)
                loadProduct(force = true)
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                updateClubsState {
                    it.copy(
                        isMutating = false,
                        sharedReadingErrors = it.sharedReadingErrors +
                            (clubId to sharedReadingUpdateErrorMessage(
                                error,
                                mutableState.value.language,
                                copy,
                                copy.text("sharedReadingUpdateFailed", mutableState.value.language),
                            )),
                    )
                }
            }
        }
    }

    /**
     * Applies the complete response from `selectPendingClubReading` to cached Club
     * projections before the detail, round, and library refreshes begin.
     */
    private fun installReturnedClubReading(
        clubId: String,
        expectedReadingId: String,
        updated: ClubReading,
    ) {
        if (updated.id != expectedReadingId) return
        mutableState.update { current ->
            val snapshot = current.product.clubs.snapshots[clubId]
            if (snapshot == null) return@update current

            val existing = snapshot.readings.firstOrNull { it.id == expectedReadingId }
            if (existing != null &&
                (existing.clubMembershipId != updated.clubMembershipId ||
                    existing.clubBookId != updated.clubBookId)
            ) {
                // A response for a different identity must never overwrite the cached
                // row that owns this ClubReading id.
                return@update current
            }

            val readings = snapshot.readings.toMutableList()
            val index = readings.indexOfFirst { it.id == expectedReadingId }
            if (index >= 0) readings[index] = updated else readings += updated

            val rounds = current.product.clubs.sharedReadingRounds.mapValues { (_, values) ->
                values.map { round ->
                    if (round.readings.any { it.id == expectedReadingId }) {
                        round.copy(readings = round.readings.map { reading ->
                            if (reading.id == expectedReadingId) updated else reading
                        })
                    } else {
                        round
                    }
                }
            }

            current.copy(
                product = current.product.copy(
                    clubs = current.product.clubs.copy(
                        snapshots = current.product.clubs.snapshots + (
                            clubId to snapshot.copy(readings = readings)
                        ),
                        sharedReadingRounds = rounds,
                    )
                )
            )
        }
    }

    fun activateClubReading(clubId: String, readingId: String) {
        if (mutableState.value.product.clubs.isMutating) return
        val intent = clubReadingCreateIntent(clubId, readingId, "activate", null)
        val mutationId = mutationIdOrNull(intent) ?: return
        updateClubsState { it.copy(isMutating = true) }
        viewModelScope.launch {
            sessionRunCatching { productRepository.activateClubReading(clubId, readingId, mutationId) }
                .onSuccess {
                    mutationIntents.complete(intent)
                    mutableState.update { current ->
                        current.copy(
                            product = current.product.copy(
                                clubs = current.product.clubs.copy(isMutating = false),
                                toast = copy.text("clubReadingResumed", current.language),
                            )
                        )
                    }
                    loadProduct(force = true)
                }
                .onFailure { error ->
                    mutationIntents.fail(intent, error)
                    mutableState.update { current ->
                        current.copy(
                            product = current.product.copy(
                                clubs = current.product.clubs.copy(isMutating = false),
                                toast = copy.apiErrorMessage(
                                    code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)
                                        ?.code
                                        ?.rawValue,
                                    language = current.language,
                                    fallback = copy.text("clubReadingResumeFailed", current.language),
                                ),
                            )
                        )
                    }
                }
        }
    }

    internal fun refreshClubAfterAcceptedMutation(clubId: String) {
        updateClubsState {
            it.copy(
                acceptedMutationRefreshClubIds = it.acceptedMutationRefreshClubIds + clubId,
                detailErrors = it.detailErrors - clubId,
            )
        }
        loadClub(clubId, force = true)
    }

    fun createClubReading(
        clubId: String,
        clubBookId: String,
        selection: String,
        readingRecordId: String?,
    ) {
        if (mutableState.value.product.clubs.isMutating) return
        val intent = clubReadingCreateIntent(clubId, clubBookId, selection, readingRecordId)
        val mutationId = mutationIdOrNull(intent) ?: return
        setClubMutation(active = true)
        viewModelScope.launch {
            sessionRunCatching {
                if (selection == "start_new") {
                    val clubBook = mutableState.value.product.clubs.snapshots[clubId]
                        ?.books?.firstOrNull { it.id == clubBookId }
                    val alreadyOwned = clubBook?.let { target ->
                        mutableState.value.product.library.entries.any { entry ->
                            entry.book.source == target.book.source &&
                                (entry.book.id == target.book.id ||
                                    (!target.book.externalId.isNullOrBlank() &&
                                        target.book.externalId == entry.book.externalId))
                        }
                    } == true
                    val externalId = clubBook?.book?.externalId
                    if (!alreadyOwned && !externalId.isNullOrBlank() &&
                        BookSearchItem.Source.isProvider(clubBook.book.source)
                    ) {
                        val personalIntent = userBookAddIntent(externalId)
                        val personalMutationId = mutationIntents.idFor(personalIntent)
                        val personalResult = sessionRunCatching {
                            productRepository.addUserBook(
                                source = clubBook.book.source,
                                externalId = externalId,
                                mutationId = personalMutationId,
                            )
                        }
                        personalResult.onSuccess {
                            mutationIntents.complete(personalIntent)
                            insertUserBook(it)
                            refreshClubProjectionsAfterLibraryMutation(it.id)
                        }.onFailure { error -> mutationIntents.fail(personalIntent, error) }
                    }
                }
                productRepository.createClubReading(
                    clubId,
                    clubBookId,
                    selection,
                    readingRecordId,
                    mutationId,
                )
            }.onSuccess {
                mutationIntents.complete(intent)
                closeAllSheets()
                setClubMutation(active = false)
                showToast("clubReadingStartedToast")
                productHasLoaded = false
                loadProduct(force = true)
                loadClub(clubId, force = true)
            }.onFailure {
                mutationIntents.fail(intent, it)
                setClubFailure(it, "clubReadingSetupFailed")
            }
        }
    }

    fun withdrawClubReading(clubId: String, readingId: String) {
        if (mutableState.value.product.clubs.isMutating) return
        val intent = clubReadingWithdrawalIntent(clubId, readingId)
        val mutationId = mutationIdOrNull(intent) ?: return
        setClubMutation(active = true)
        viewModelScope.launch {
            sessionRunCatching { productRepository.withdrawClubReading(clubId, readingId, mutationId) }
                .onSuccess {
                    mutationIntents.complete(intent)
                    setClubMutation(active = false)
                    closeAllSheets()
                    showToast("clubRemoveReadingSuccess")
                    refreshClubAfterAcceptedMutation(clubId)
                }
                .onFailure {
                    mutationIntents.fail(intent, it)
                    setClubFailure(it, "clubRemoveReadingUnknown")
                }
        }
    }
}
