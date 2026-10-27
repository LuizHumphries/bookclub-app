package com.bookclub.app.feature.library.store

import com.bookclub.app.feature.clubs.detail.models.ClubSnapshot
import com.bookclub.app.feature.clubs.models.APIClub
import com.bookclub.app.feature.clubs.models.ClubBookAudienceOption
import com.bookclub.app.feature.clubs.models.ClubSummary
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.library.models.LibraryFilter
import com.bookclub.app.feature.library.models.LibraryQuery
import com.bookclub.app.feature.userbook.models.APIBook
import com.bookclub.app.feature.clubs.services.fetchSnapshot

val LibraryStore.activeReading: LibraryBook?
    get() = homeReadings.firstOrNull()

val LibraryStore.homeReadings: List<LibraryBook>
    get() {
        val reading = books.filter { it.status?.wireValue == "reading" }
        if (reading.isNotEmpty()) return reading
        val paused = books.filter { it.status?.wireValue == "paused" }
        if (paused.isNotEmpty()) return paused
        return books.firstOrNull { it.isWantToRead }?.let(::listOf).orEmpty()
    }

val LibraryStore.focusClub: ClubSummary?
    get() = homeClubs.firstOrNull()

val LibraryStore.homeClubs: List<ClubSummary>
    get() {
        val focus = clubs.firstOrNull { it.reading?.isOnPace == false } ?: clubs.firstOrNull() ?: return emptyList()
        return listOf(focus) + clubs.filterNot { it.id == focus.id }
    }

val LibraryStore.preferredLibraryFilter: LibraryFilter
    get() = listOf(LibraryFilter.Reading, LibraryFilter.WantToRead, LibraryFilter.Paused, LibraryFilter.Finished, LibraryFilter.All)
        .firstOrNull { entries(it).isNotEmpty() } ?: LibraryFilter.All

fun LibraryStore.entries(forFilter: LibraryFilter): List<LibraryBook> =
    entries(forFilter, LibraryQuery())

fun LibraryStore.entries(forFilter: LibraryFilter, query: LibraryQuery): List<LibraryBook> =
    query.applyTo(books, forFilter)

fun LibraryStore.book(id: String): LibraryBook? = books.firstOrNull { it.id == id }

fun LibraryStore.connectedClub(forEntry: LibraryBook): ClubSummary? = clubs.firstOrNull { club ->
    club.bookConnections.any { it.matches(forEntry.book) && it.hasViewerReading }
}

suspend fun LibraryStore.annotationAudienceOptions(forBook: APIBook): List<ClubBookAudienceOption> {
    val service = clubService ?: return emptyList()
    val session = sessionGeneration
    val accountID = activeAccountID
    val result = mutableListOf<ClubBookAudienceOption>()
    for (summary in clubs.filterNot { it.isRestricted }) {
        if (!isCurrentSession(session, accountID)) return emptyList()
        if (summary.bookConnections.none { it.matches(forBook) }) continue
        val snapshot = try {
            service.fetchSnapshot(summary.id)
        } catch (error: kotlinx.coroutines.CancellationException) {
            throw error
        } catch (_: Throwable) {
            null
        } ?: continue
        if (!isCurrentSession(session, accountID)) return emptyList()
        val option = snapshot.availableAudienceOption(summary, forBook) ?: continue
        result += option
    }
    return if (isCurrentSession(session, accountID)) result.sortedBy { it.clubName.lowercase() } else emptyList()
}

suspend fun LibraryStore.pageReactionAudienceOptions(forBook: APIBook): List<ClubBookAudienceOption> {
    val service = clubService ?: return emptyList()
    val result = mutableListOf<ClubBookAudienceOption>()
    for (summary in clubs.filterNot { it.isRestricted }) {
        if (summary.bookConnections.none { it.matches(forBook) }) continue
        val snapshot = service.fetchSnapshot(summary.id)
        val option = snapshot.availableAudienceOption(summary, forBook) ?: continue
        result += option
    }
    return result.sortedBy { it.clubName.lowercase() }
}

private fun ClubSnapshot.availableAudienceOption(summary: ClubSummary, book: APIBook): ClubBookAudienceOption? {
    if (club.isRestricted || club.state != com.bookclub.app.feature.clubs.models.ClubState.Open ||
        club.viewerMembership?.state != "active") return null
    val target = books.firstOrNull { row ->
        row.state == "available" && (row.book.id == book.id ||
            (row.book.source == book.source && !row.book.externalId.isNullOrBlank() && row.book.externalId == book.externalId))
    } ?: return null
    return ClubBookAudienceOption(summary.id, summary.name, target.id, target.book.id)
}

fun LibraryStore.clubDataRefreshRevision(forClubID: String): Long =
    state.value.clubDataRefreshRevisions[forClubID] ?: 0L

fun LibraryStore.clubDataRefreshFailed(forClubID: String): Boolean =
    state.value.clubDataRefreshFailureStates[forClubID] ?: false
