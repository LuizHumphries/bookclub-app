package com.bookclub.app.feature.clubs

import com.bookclub.app.app.*
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.product.ClubBookMutation
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.userbook.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class ClubBooksController(
    private val store: SessionStore,
    private val productRepository: ProductRepository,
    private val copy: ProductCopy,
    private val mutationIntents: MutationIntentStore,
    helpers: SessionHelpers,
    host: ClubBooksHost,
) : SessionHelpers by helpers, ClubBooksHost by host {
    private val mutableState = store.mutableState
    private val viewModelScope = store.scope
    private var sessionGeneration: Long by store::sessionGeneration

    fun addClubBook(clubId: String, searchBookId: String) {
        val clubs = mutableState.value.product.clubs
        if (clubs.bookPickerAddingId != null) return
        if (clubs.snapshots[clubId]?.bookPolicy?.isAtCapacity == true) {
            updateClubsState {
                it.copy(
                    bookPickerAddingId = null,
                    bookPickerError = copy.text("clubBookFull", mutableState.value.language),
                )
            }
            return
        }
        val item = mutableState.value.product.clubs.bookPickerResults.firstOrNull { it.id == searchBookId }
        val externalId = item?.externalId ?: return
        val intent = clubBookCreateIntent(clubId, externalId)
        val mutationId = mutationIdOrNull(intent) ?: return
        val mutationGeneration = ++bookPickerMutationGeneration
        bookPickerMutationIntent = intent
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
            sessionRunCatching { productRepository.createClubBook(clubId, externalId, mutationId) }
                .onSuccess { clubBook ->
                    if (mutationGeneration != bookPickerMutationGeneration ||
                        bookPickerMutationIntent != intent
                    ) return@onSuccess
                    mutationIntents.complete(intent)
                    bookPickerMutationIntent = null
                    replaceClubBook(
                        clubId,
                        clubBook,
                        availableBookDelta = if (clubBook.state == "available") 1 else 0,
                    )
                    closeAllSheets()
                    showToast("clubBookAddedToast")
                }
                .onFailure { error ->
                    if (mutationGeneration != bookPickerMutationGeneration ||
                        bookPickerMutationIntent != intent
                    ) return@onFailure
                    mutationIntents.fail(intent, error)
                    bookPickerMutationIntent = null
                    val code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)
                        ?.code
                        ?.rawValue
                    val message = copy.apiErrorMessage(
                        code = code,
                        language = mutableState.value.language,
                        fallback = copy.text("clubBookAddFailed", mutableState.value.language),
                    )
                    updateClubsState { clubs ->
                        clubs.copy(
                            bookPickerAddingId = null,
                            bookPickerError = message,
                        )
                    }
                    if (code == "CLUB_BOOK_LIMIT_REACHED") loadClub(clubId, force = true)
                }
        }
    }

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
        val intent = pastReadCreateIntent(clubId, externalId, draft)
        val mutationId = mutationIdOrNull(intent) ?: return
        val mutationGeneration = ++bookPickerMutationGeneration
        bookPickerMutationIntent = intent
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
                    externalId = externalId,
                    mutationId = mutationId,
                    memberCompletionSelection = draft.memberCompletionSelection,
                    notReadMembershipIds = draft.notReadMembershipIds,
                    readOn = draft.readOn,
                    rereadMembershipIds = draft.rereadMembershipIds,
                )
            }
                .onSuccess { clubBook ->
                    if (mutationGeneration != bookPickerMutationGeneration || bookPickerMutationIntent != intent) return@onSuccess
                    if (clubBook.clubId != clubId || clubBook.state != "past_read") {
                        mutationIntents.fail(intent, IllegalStateException("createPastReadClubBook response mismatch"))
                        bookPickerMutationIntent = null
                        updateClubsState { current ->
                            current.copy(
                                bookPickerAddingId = null,
                                bookPickerError = copy.text("clubBookAddFailed", mutableState.value.language),
                            )
                        }
                        return@onSuccess
                    }
                    mutationIntents.complete(intent)
                    bookPickerMutationIntent = null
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
                    if (mutationGeneration != bookPickerMutationGeneration || bookPickerMutationIntent != intent) return@onFailure
                    mutationIntents.fail(intent, error)
                    bookPickerMutationIntent = null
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

    fun updateClubBookSearchTerm(value: String) {
        updateClubsState { it.copy(bookPickerTerm = value, bookPickerError = null) }
    }

    fun submitClubBookSearch() {
        val query = mutableState.value.product.clubs.bookPickerTerm.trim()
        if (query.length < 2) return

        when (val decision = clubBookSearchGate.begin(query)) {
            ClubBookSearchRequestDecision.InFlight -> return
            is ClubBookSearchRequestDecision.Cached -> {
                clubBookSearchJob?.cancel()
                clubBookSearchJob = null
                clubBookSearchGeneration += 1L
                updateClubsState {
                    it.copy(
                        bookPickerResults = decision.items,
                        bookPickerIsSearching = false,
                        bookPickerHasSearched = true,
                        bookPickerError = null,
                    )
                }
                return
            }
            ClubBookSearchRequestDecision.Start -> Unit
        }

        clubBookSearchJob?.cancel()
        clubBookSearchGeneration += 1L
        val generation = clubBookSearchGeneration
        updateClubsState {
            it.copy(
                bookPickerIsSearching = true,
                bookPickerHasSearched = true,
                bookPickerError = null,
            )
        }
        clubBookSearchJob = viewModelScope.launch {
            sessionRunCatching { productRepository.searchBooks(query, 1) }
                .onSuccess { page ->
                    if (generation != clubBookSearchGeneration ||
                        !clubBookSearchGate.complete(query, page.items)
                    ) return@onSuccess
                    updateClubsState {
                        it.copy(
                            bookPickerResults = page.items,
                            bookPickerIsSearching = false,
                            bookPickerError = null,
                        )
                    }
                }
                .onFailure {
                    if (generation != clubBookSearchGeneration ||
                        !clubBookSearchGate.fail(query)
                    ) return@onFailure
                    updateClubsState { clubs ->
                        clubs.copy(
                            bookPickerResults = emptyList(),
                            bookPickerIsSearching = false,
                            bookPickerError = copy.text("clubBookSearchFailed", mutableState.value.language),
                        )
                    }
                }
        }
    }

    fun mutateClubBook(
        clubId: String,
        clubBookId: String,
        mutation: ClubBookMutation,
    ) {
        if (mutableState.value.product.clubs.isMutating) return
        val action = if (mutation == ClubBookMutation.Archive) "archive" else "unarchive"
        val intent = clubBookMutationIntent(clubId, clubBookId, action)
        val mutationId = mutationIdOrNull(intent) ?: return
        setClubMutation(active = true)
        viewModelScope.launch {
            sessionRunCatching { productRepository.mutateClubBook(clubId, clubBookId, mutation, mutationId) }
                .onSuccess { returned ->
                    mutationIntents.complete(intent)
                    replaceClubBook(clubId, returned)
                    setClubMutation(active = false)
                    closeAllSheets()
                    showToast(
                        if (mutation == ClubBookMutation.Archive) "clubBookArchivedToast"
                        else "clubBookUnarchivedToast"
                    )
                    refreshClubAfterAcceptedMutation(clubId)
                }
                .onFailure {
                    mutationIntents.fail(intent, it)
                    setClubFailure(it, "clubBookManagementFailure")
                }
        }
    }

    fun finishClubBook(clubId: String, clubBookId: String) {
        if (mutableState.value.product.clubs.isMutating) return
        val snapshot = mutableState.value.product.clubs.snapshots[clubId] ?: return
        if (!canManageClubBooks(snapshot) ||
            snapshot.club.readingMode == "shared_reading" ||
            snapshot.books.firstOrNull { it.id == clubBookId }?.state != "available"
        ) return
        val intent = clubBookMutationIntent(clubId, clubBookId, "finish")
        val mutationId = mutationIdOrNull(intent) ?: return
        setClubMutation(active = true)
        viewModelScope.launch {
            sessionRunCatching { productRepository.finishClubBook(clubId, clubBookId, mutationId) }
                .onSuccess { returned ->
                    if (returned.id != clubBookId || returned.clubId != clubId || returned.state != "past_read") {
                        mutationIntents.fail(intent, IllegalStateException("finishClubBook response mismatch"))
                        setClubFailure(IllegalStateException("finishClubBook response mismatch"), "clubBookManagementFailure")
                        return@onSuccess
                    }
                    mutationIntents.complete(intent)
                    replaceClubBook(clubId, returned)
                    setClubMutation(active = false)
                    closeAllSheets()
                    showToast("clubBookFinishedToast")
                    refreshClubAfterAcceptedMutation(clubId)
                }
                .onFailure {
                    mutationIntents.fail(intent, it)
                    setClubFailure(it, "clubBookManagementFailure")
                }
        }
    }

    private fun canManageClubBooks(snapshot: ClubSnapshot): Boolean {
        val viewer = snapshot.club.viewerMembership ?: return false
        if (snapshot.club.state != "open" || viewer.state != "active" || viewer.role !in setOf("owner", "admin")) {
            return false
        }
        val roster = snapshot.memberships.singleOrNull { it.id == viewer.id } ?: return false
        return roster.state == "active" && roster.role == viewer.role
    }

    fun extendClubBookGrace(clubId: String, clubBookId: String) {
        if (mutableState.value.product.clubs.isMutating) return
        val snapshot = mutableState.value.product.clubs.snapshots[clubId] ?: return
        if (!canManageClubBooks(snapshot) ||
            snapshot.club.readingMode == "shared_reading" ||
            snapshot.books.firstOrNull { it.id == clubBookId }?.state != "available"
        ) return
        val intent = clubBookMutationIntent(clubId, clubBookId, "grace")
        val mutationId = mutationIdOrNull(intent) ?: return
        setClubMutation(active = true)
        viewModelScope.launch {
            sessionRunCatching { productRepository.extendClubBookGrace(clubId, clubBookId, mutationId) }
                .onSuccess { returned ->
                    if (returned.id != clubBookId || returned.clubId != clubId || returned.state != "available") {
                        mutationIntents.fail(intent, IllegalStateException("extendClubBookGrace response mismatch"))
                        setClubFailure(IllegalStateException("extendClubBookGrace response mismatch"), "clubBookManagementFailure")
                        return@onSuccess
                    }
                    mutationIntents.complete(intent)
                    replaceClubBook(clubId, returned)
                    setClubMutation(active = false)
                    closeAllSheets()
                    showToast("clubBookGraceToast")
                    refreshClubAfterAcceptedMutation(clubId)
                }
                .onFailure {
                    mutationIntents.fail(intent, it)
                    setClubFailure(it, "clubBookManagementFailure")
                }
        }
    }

    fun deleteClubBook(
        clubId: String,
        clubBookId: String,
    ) {
        if (mutableState.value.product.clubs.isMutating) return
        val intent = clubBookMutationIntent(clubId, clubBookId, "delete")
        val mutationId = mutationIdOrNull(intent) ?: return
        setClubMutation(active = true)
        viewModelScope.launch {
            sessionRunCatching { productRepository.deleteClubBook(clubId, clubBookId, mutationId) }
                .onSuccess {
                    mutationIntents.complete(intent)
                    mutableState.update { current ->
                        val snapshot = current.product.clubs.snapshots[clubId]
                        current.copy(
                            detailRoute = AppRoute.Club(clubId),
                            detailBackStack = emptyList(),
                            product = current.product.copy(
                                clubs = current.product.clubs.copy(
                                    isMutating = false,
                                    snapshots = if (snapshot == null) current.product.clubs.snapshots else
                                        current.product.clubs.snapshots + (
                                            clubId to snapshot.copy(
                                                books = snapshot.books.filterNot { it.id == clubBookId }
                                            )
                                        ),
                                ),
                                sheet = null,
                                sheetBackStack = emptyList(),
                                toast = copy.text("clubBookDeletedToast", current.language),
                            )
                        )
                    }
                }
                .onFailure { error ->
                    mutationIntents.fail(intent, error)
                    val code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue
                    setClubFailure(
                        error,
                        if (code == "CLUB_BOOK_IN_USE") "clubBookInUseBody" else "clubBookManagementFailure",
                    )
                }
        }
    }

    internal var clubBookSearchJob: Job? = null

    internal var clubBookSearchGeneration = 0L

    internal var bookPickerMutationGeneration = 0L

    internal var bookPickerMutationIntent: MutationIntent? = null

    internal val clubBookSearchGate = ClubBookSearchRequestGate()
}
