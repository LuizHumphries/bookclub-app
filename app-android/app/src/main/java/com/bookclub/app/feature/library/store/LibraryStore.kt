package com.bookclub.app.feature.library.store

import com.bookclub.app.core.auth.pendingmutations.PendingMutationAccountScope
import com.bookclub.app.core.auth.pendingmutations.PendingMutationJournal
import com.bookclub.app.feature.clubs.detail.models.ClubSnapshot
import com.bookclub.app.feature.clubs.models.APIClub
import com.bookclub.app.feature.clubs.models.ClubJoinFeedback
import com.bookclub.app.feature.clubs.models.ClubSummary
import com.bookclub.app.feature.clubs.services.ClubService
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.userbook.models.APIUserBook
import com.bookclub.app.feature.userbook.models.APIReadingRecord
import com.bookclub.app.feature.userbook.services.UserBookService
import com.bookclub.app.feature.library.models.parseLibraryInstant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Session-owned projection shared by Library, Home, Search, UserBook and Club connections.
 *
 * As on iOS, accepted server mutations update this projection before any background refresh,
 * so every screen sees the same book and reading state. Compose observes the immutable
 * [state] snapshot through StateFlow; this is the Android observation adapter for SwiftUI
 * Observation, not a second data owner.
 */
class LibraryStore internal constructor(
    internal val service: UserBookService? = null,
    internal val clubService: ClubService? = null,
    internal val pendingMutationJournal: PendingMutationJournal? = null,
    pendingMutationAccountScope: PendingMutationAccountScope? = null,
    internal val scope: CoroutineScope,
    books: List<LibraryBook> = emptyList(),
    clubs: List<ClubSummary> = emptyList(),
    accountID: String? = null,
) {
    private val mutableState = MutableStateFlow(
        LibraryState(
            books = books,
            clubs = clubs,
            isInitialLoad = service != null,
        ),
    )
    val state: StateFlow<LibraryState> = mutableState.asStateFlow()

    val books: List<LibraryBook> get() = mutableState.value.books
    val clubs: List<ClubSummary> get() = mutableState.value.clubs
    val clubJoinFeedback: ClubJoinFeedback? get() = mutableState.value.clubJoinFeedback
    val isLoading: Boolean get() = mutableState.value.isLoading
    val loadFailed: Boolean get() = mutableState.value.loadFailed
    val isInitialLoad: Boolean get() = mutableState.value.isInitialLoad
    val mutationReconciliationRequired: Boolean get() = mutableState.value.mutationReconciliationRequired
    val clubDataRevision: Long get() = mutableState.value.clubDataRevision
    val clubDataRefreshClubIDs: Set<String> get() = mutableState.value.clubDataRefreshClubIDs
    val clubDataRefreshFailures: Set<String> get() = mutableState.value.clubDataRefreshFailures

    internal var hasLoaded: Boolean = false
    /** Fences requests started under an earlier account/session on this retained ViewModel store. */
    internal var sessionGeneration: Long = 0L
    internal var initialLoadRecoveryPending: Boolean = false
    internal var loadTask: Deferred<Boolean>? = null
    internal var reloadGeneration: Long = 0L
    internal val pendingMutationAccountScope: PendingMutationAccountScope = pendingMutationAccountScope
        ?: PendingMutationAccountScope(accountID = accountID, journal = pendingMutationJournal)
    private var boundAccountID: String? = normalizeAccountID(accountID ?: this.pendingMutationAccountScope.accountID)
    internal val activeAccountID: String? get() = pendingMutationAccountScope.accountID
    internal var nextClubDataRefreshGeneration: Long = 0L
    internal val clubDataRefreshGenerations = mutableMapOf<String, Long>()
    internal val clubRemovalTombstones = mutableMapOf<String, Long>()
    internal val acceptedClubOverlays = mutableMapOf<String, AcceptedClubOverlay>()
    internal val acceptedClubOverlayOrder = mutableListOf<String>()
    internal val authoritativeClubOverlays = mutableMapOf<String, AuthoritativeClubOverlay>()
    internal val authoritativeClubOverlayOrder = mutableListOf<String>()
    internal val pendingMutationIDs = mutableMapOf<String, String>()
    internal val pendingCompletionCorrections = mutableMapOf<String, PendingCompletionCorrection>()

    internal fun updateState(transform: (LibraryState) -> LibraryState) {
        mutableState.update(transform)
    }

    internal fun currentState(): LibraryState = mutableState.value

    internal fun isCurrentSession(generation: Long, accountID: String? = activeAccountID): Boolean =
        sessionGeneration == generation && activeAccountID == accountID

    internal fun bindAccount(accountID: String?) {
        val nextAccountID = normalizeAccountID(accountID)
        if (boundAccountID != nextAccountID) {
            pendingMutationAccountScope.bind(nextAccountID)
            boundAccountID = nextAccountID
            sessionGeneration += 1L
            loadTask?.cancel()
            loadTask = null
            reloadGeneration += 1L
            hasLoaded = false
            initialLoadRecoveryPending = false
            pendingMutationIDs.clear()
            pendingCompletionCorrections.clear()
            clubDataRefreshGenerations.clear()
            clubRemovalTombstones.clear()
            acceptedClubOverlays.clear()
            acceptedClubOverlayOrder.clear()
            authoritativeClubOverlays.clear()
            authoritativeClubOverlayOrder.clear()
            clubService?.clearForSessionLoss()
            mutableState.value = LibraryState(isInitialLoad = service != null)
        }
    }

    private fun normalizeAccountID(value: String?): String? = value?.trim()?.takeIf(String::isNotEmpty)

    internal data class AcceptedClubOverlay(
        val summary: ClubSummary,
        val minimumReconcileGeneration: Long,
    )

    internal data class AuthoritativeClubOverlay(
        val club: APIClub,
        val summary: ClubSummary,
        val minimumReconcileGeneration: Long,
    )

    internal data class PendingCompletionCorrection(
        val bookID: String,
        val oldRecordID: String,
        val deletionMutationID: String,
        val replacementMutationID: String,
        var deletionCompleted: Boolean,
    )

    companion object {
        /** The newest record drives the current card; older records remain history. */
        fun join(userBooks: List<APIUserBook>, records: List<APIReadingRecord>): List<LibraryBook> {
            val byUserBook = records.groupBy(APIReadingRecord::userBookId)
            return userBooks.map { userBook ->
                val history = byUserBook[userBook.id].orEmpty()
                    .sortedByDescending { parseLibraryInstant(it.updatedAt) }
                LibraryBook(userBook = userBook, record = history.firstOrNull(), history = history)
            }.sortedWith { left, right ->
                val leftActivity = left.lastActivity
                val rightActivity = right.lastActivity
                val activityOrder = when {
                    leftActivity == null && rightActivity == null -> 0
                    leftActivity == null -> 1
                    rightActivity == null -> -1
                    else -> rightActivity.compareTo(leftActivity)
                }
                if (activityOrder != 0) activityOrder else left.id.compareTo(right.id)
            }
        }
    }
}
