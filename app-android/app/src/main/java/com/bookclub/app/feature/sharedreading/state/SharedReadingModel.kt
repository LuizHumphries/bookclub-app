package com.bookclub.app.feature.sharedreading.state

import androidx.compose.runtime.*
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.services.ClubService
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.library.store.LibraryStore
import com.bookclub.app.feature.sharedreading.models.*
import java.util.Locale
import kotlinx.coroutines.CancellationException

/** The Shared Reading route owns this model; the shell remains the session authority. */
internal class SharedReadingModel(val clubID: String, val store: LibraryStore, val service: ClubService) {
    private val presentationSessionGeneration = service.sessionGeneration
    var rounds by mutableStateOf<List<APISharedReadingRound>>(emptyList())
    var isLoading by mutableStateOf(true)
    var hasLoaded by mutableStateOf(false)
    var hasObservedRoundResponse = false
    var loadGeneration = 0L
    var isSubmitting by mutableStateOf(false)
    var errorMessage by mutableStateOf<String?>(null)
    var showingSetup by mutableStateOf(false)
    var editingRound by mutableStateOf<APISharedReadingRound?>(null)
    var participantSelectionRound by mutableStateOf<APISharedReadingRound?>(null)
    var immediateRoundToSelectID: String? = null
    val pendingSelectionMutationIDs = mutableMapOf<String, String>()
    var lastClubDataRefreshRevision = 0L
    var locallyFinalizedBookDates by mutableStateOf<Map<String, String>>(emptyMap())
    var sharedReadingCompletion by mutableStateOf<SharedReadingCompletion?>(null)
    val celebratedRoundIDs = mutableSetOf<String>()
    var club: APIClub? = null; private set
    var books: List<APIClubBook> = emptyList(); private set
    lateinit var copy: BookclubCopy; private set
    var locale: Locale = Locale.getDefault(); private set

    fun bind(club: APIClub?, books: List<APIClubBook>, copy: BookclubCopy, locale: Locale) {
        this.club = club; this.books = books; this.copy = copy; this.locale = locale
    }
    val canManage get() = club?.let { it.state == ClubState.Open && it.viewerMembership?.state == "active" && ClubAccess.canManage(it.viewerMembership.role) } == true
    val canSelectPendingParticipant get() = club?.state == ClubState.Open && club?.viewerMembership?.state == "active"
    val currentRound get() = rounds.firstOrNull { it.state == SharedReadingRoundState.Active }
        ?: rounds.firstOrNull { it.state == SharedReadingRoundState.Scheduled } ?: rounds.firstOrNull { !it.state.isKnown }
    val linkedLibraryBookForCurrentRound: LibraryBook?
        get() {
            val round = currentRound ?: return null
            val book = displayedBooks.firstOrNull { it.id == round.clubBookId } ?: return null
            val reading = round.readings.firstOrNull { it.clubMembershipId == club?.viewerMembership?.id && it.outcome == null }
            if (reading?.lifecycle in setOf("pending", "suspended")) return null
            return store.books.firstOrNull { it.book.source == book.book.source &&
                (it.book.id == book.book.id || (it.book.externalId != null && it.book.externalId == book.book.externalId)) }
        }
    val eligibleBooks get() = displayedBooks.filter { it.state == "available" && it.id !in rounds.map(APISharedReadingRound::clubBookId) }
    val displayedBooks get() = books.map { book -> locallyFinalizedBookDates[book.id]?.let { book.asPastRead(it) } ?: book }
    val finalizedRounds get() = rounds.filter { it.state == SharedReadingRoundState.Finalized }
    internal fun isCurrentSession() = service.sessionGeneration == presentationSessionGeneration
    internal fun ensureCurrentSession() { if (!isCurrentSession()) throw CancellationException("Shared Reading session ended") }
    companion object { fun isoString(date: java.time.Instant): String = date.truncatedTo(java.time.temporal.ChronoUnit.SECONDS).toString() }
    enum class RoundCommand { Start, Finalize }
}
