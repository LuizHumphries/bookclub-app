package com.bookclub.app.feature.clubs.state

import com.bookclub.app.app.*
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.userbook.*
import kotlinx.coroutines.launch
import com.bookclub.app.feature.clubs.state.ClubBookPickerFence
import com.bookclub.app.feature.clubs.state.ClubBooksHost

/** Past-read Club books: add with draft, resolve reviews and confirm imports. */
internal class ClubPastReadController(
    store: SessionStore,
    private val productRepository: ProductRepository,
    private val copy: ProductCopy,
    private val mutationIntents: MutationIntentStore,
    private val pickerFence: ClubBookPickerFence,
    helpers: SessionHelpers,
    host: ClubBooksHost,
) : SessionHelpers by helpers, ClubBooksHost by host {
    private val mutableState = store.mutableState
    private val viewModelScope = store.scope
    private var sessionGeneration: Long by store::sessionGeneration

    fun addPastReadClubBook(clubId: String, searchBookId: String) {
        addPastReadClubBookWithDraft(clubId, searchBookId, PastReadImportDraft())
    }

    fun addPastReadClubBookWithDraft(
        clubId: String,
        searchBookId: String,
        draft: PastReadImportDraft,
    ) {
        val clubs = mutableState.value.product.clubs
        if (clubs.bookPickerAddingId != null) return
        val item = clubs.bookPickerResults.firstOrNull { it.id == searchBookId }
        val externalId = item?.externalId ?: return
        val source = item.source.rawValue
        val intent = pastReadCreateIntent(clubId, source, externalId, draft)
        val mutationId = mutationIdOrNull(intent) ?: return
        val mutationGeneration = ++pickerFence.bookPickerMutationGeneration
        pickerFence.bookPickerMutationIntent = intent
        updateClubsState {
            it.copy(
                bookPickerAddingId = searchBookId,
                bookPickerError = null,
                mutationMessage = null,
                mutationFailed = false,
                mutationErrorCode = null,
            )
        }
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.createPastReadClubBook(
                    clubId = clubId,
                    source = source,
                    externalId = externalId,
                    mutationId = mutationId,
                    memberCompletionSelection = draft.memberCompletionSelection,
                    notReadMembershipIds = draft.notReadMembershipIds,
                    readOn = draft.readOn,
                    rereadMembershipIds = draft.rereadMembershipIds,
                )
            }
                .onSuccess { clubBook ->
                    if (mutationGeneration != pickerFence.bookPickerMutationGeneration || pickerFence.bookPickerMutationIntent != intent) return@onSuccess
                    if (clubBook.clubId != clubId || clubBook.state != "past_read") {
                        mutationIntents.fail(intent, IllegalStateException("createPastReadClubBook response mismatch"))
                        pickerFence.bookPickerMutationIntent = null
                        updateClubsState { current ->
                            current.copy(
                                bookPickerAddingId = null,
                                bookPickerError = copy.text("clubBookAddFailed", mutableState.value.language),
                            )
                        }
                        return@onSuccess
                    }
                    mutationIntents.complete(intent)
                    pickerFence.bookPickerMutationIntent = null
                    replaceClubBook(clubId, clubBook, availableBookDelta = 0)
                    updateClubsState {
                        it.copy(
                            bookPickerAddingId = null,
                            bookPickerError = null,
                        )
                    }
                    // Keep the past-read picker available for consecutive imports.
                    showToast("clubBookFinishedToast")
                }
                .onFailure { error ->
                    if (mutationGeneration != pickerFence.bookPickerMutationGeneration || pickerFence.bookPickerMutationIntent != intent) return@onFailure
                    mutationIntents.fail(intent, error)
                    pickerFence.bookPickerMutationIntent = null
                    val code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue
                    updateClubsState { current ->
                        current.copy(
                            bookPickerAddingId = null,
                            bookPickerError = copy.apiErrorMessage(
                                code = code,
                                language = mutableState.value.language,
                                fallback = copy.text("clubBookAddFailed", mutableState.value.language),
                            ),
                        )
                    }
                }
        }
    }

    fun resolvePastReadReview(clubId: String, clubBookId: String, outcome: String) {
        val clubs = mutableState.value.product.clubs
        val key = pastReadReviewKey(clubId, clubBookId)
        if (key in clubs.pastReadReviewMutatingKeys || clubs.isMutating) return
        val intent = pastReadReviewIntent(clubId, clubBookId, outcome)
        val mutationId = mutationIdOrNull(intent) ?: return
        updateClubsState { state ->
            state.copy(
                isMutating = true,
                pastReadReviewMutatingKeys = state.pastReadReviewMutatingKeys + key,
                pastReadReviewErrors = state.pastReadReviewErrors - clubId,
            )
        }
        val capturedSessionGeneration = sessionGeneration
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.resolvePastReadReview(clubId, clubBookId, outcome, mutationId)
            }
                .onSuccess { resolved ->
                    if (capturedSessionGeneration != sessionGeneration) return@onSuccess
                    mutationIntents.complete(intent)
                    updateClubsState { state ->
                        val currentReviews = state.pastReadReviews[clubId].orEmpty()
                        state.copy(
                            isMutating = false,
                            pastReadReviews = state.pastReadReviews + (
                                clubId to currentReviews.map { review ->
                                    if (review.clubBookId == clubBookId) resolved else review
                                }
                            ),
                            pastReadReviewMutatingKeys = state.pastReadReviewMutatingKeys - key,
                            pastReadReviewErrors = state.pastReadReviewErrors - clubId,
                        )
                    }
                    loadPastReadReviews(clubId, force = true)
                    loadProduct(force = true)
                    loadBadges(force = true)
                }
                .onFailure { error ->
                    if (capturedSessionGeneration != sessionGeneration) return@onFailure
                    mutationIntents.fail(intent, error)
                    updateClubsState { state ->
                        state.copy(
                            isMutating = false,
                            pastReadReviewMutatingKeys = state.pastReadReviewMutatingKeys - key,
                            pastReadReviewErrors = state.pastReadReviewErrors + (
                                clubId to clubError(error, mutableState.value.language, "clubBookAddFailed")
                            ),
                        )
                    }
                }
        }
    }

    fun confirmPastReadImport(clubId: String, readingRecordId: String) {
        val key = pastReadReviewKey(clubId, readingRecordId)
        val clubs = mutableState.value.product.clubs
        if (key in clubs.pastReadReviewMutatingKeys || clubs.isMutating) return
        val intent = confirmPastReadImportIntent(clubId, readingRecordId)
        val mutationId = mutationIdOrNull(intent) ?: return
        updateClubsState { state ->
            state.copy(
                isMutating = true,
                pastReadReviewMutatingKeys = state.pastReadReviewMutatingKeys + key,
                pastReadReviewErrors = state.pastReadReviewErrors - clubId,
            )
        }
        val capturedSessionGeneration = sessionGeneration
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.confirmImportedReadingRecord(readingRecordId, mutationId)
            }
                .onSuccess {
                    if (capturedSessionGeneration != sessionGeneration) return@onSuccess
                    mutationIntents.complete(intent)
                    updateClubsState { state ->
                        state.copy(
                            isMutating = false,
                            pastReadReviewMutatingKeys = state.pastReadReviewMutatingKeys - key,
                            pastReadReviewErrors = state.pastReadReviewErrors - clubId,
                        )
                    }
                    loadPastReadReviews(clubId, force = true)
                    loadProduct(force = true)
                    loadBadges(force = true)
                }
                .onFailure { error ->
                    if (capturedSessionGeneration != sessionGeneration) return@onFailure
                    mutationIntents.fail(intent, error)
                    updateClubsState { state ->
                        state.copy(
                            isMutating = false,
                            pastReadReviewMutatingKeys = state.pastReadReviewMutatingKeys - key,
                            pastReadReviewErrors = state.pastReadReviewErrors + (
                                clubId to clubError(error, mutableState.value.language, "clubBookAddFailed")
                            ),
                        )
                    }
                }
        }
    }

    fun confirmImportedReadingRecord(readingRecordId: String) {
        val key = pastReadReviewKey("personal", readingRecordId)
        val clubs = mutableState.value.product.clubs
        if (key in clubs.pastReadReviewMutatingKeys || clubs.isMutating) return
        val intent = MutationIntent.safe("reading.confirmImport", readingRecordId)
        val mutationId = mutationIdOrNull(intent) ?: return
        updateClubsState { state ->
            state.copy(
                isMutating = true,
                pastReadReviewMutatingKeys = state.pastReadReviewMutatingKeys + key,
            )
        }
        val capturedSessionGeneration = sessionGeneration
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.confirmImportedReadingRecord(readingRecordId, mutationId)
            }
                .onSuccess {
                    if (capturedSessionGeneration != sessionGeneration) return@onSuccess
                    mutationIntents.complete(intent)
                    updateClubsState { state ->
                        state.copy(
                            isMutating = false,
                            pastReadReviewMutatingKeys = state.pastReadReviewMutatingKeys - key,
                        )
                    }
                    loadProduct(force = true)
                    loadBadges(force = true)
                }
                .onFailure { error ->
                    if (capturedSessionGeneration != sessionGeneration) return@onFailure
                    mutationIntents.fail(intent, error)
                    updateClubsState { state ->
                        state.copy(
                            isMutating = false,
                            pastReadReviewMutatingKeys = state.pastReadReviewMutatingKeys - key,
                            mutationMessage = clubError(
                                error,
                                mutableState.value.language,
                                "clubBookAddFailed",
                            ),
                            mutationFailed = true,
                        )
                    }
                }
        }
    }
}
