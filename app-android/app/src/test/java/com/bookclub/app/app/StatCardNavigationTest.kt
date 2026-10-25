package com.bookclub.app.app

import com.bookclub.app.core.product.catalog.CatalogBook
import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.core.product.clubs.ClubMembership
import com.bookclub.app.core.product.clubs.ClubSnapshot
import com.bookclub.app.core.product.clubs.ClubSummary
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.core.product.library.LibraryFilter
import com.bookclub.app.feature.library.models.LibraryQuery
import com.bookclub.app.core.product.library.matches
import com.bookclub.app.core.product.userbook.ReadingRecord
import com.bookclub.app.feature.userbook.models.APIUserBook
import com.bookclub.app.feature.clubs.invitations.models.memberCount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StatCardNavigationTest {
    private val shelf = listOf(
        entry("reading", "reading"),
        entry("unknown", "mystery"),
        entry("paused", "paused"),
        entry("want", null),
        entry("finished", "completed"),
    )

    @Test
    fun onTheGoIsReadingUnknownAndPausedButNotWantToReadOrFinished() {
        val ids = shelf.filter(LibraryFilter.OnTheGo::matches).map { it.id }.toSet()
        assertEquals(setOf("reading", "unknown", "paused"), ids)
    }

    @Test
    fun everyFilterCountEqualsTheLibraryListItOpens() {
        LibraryFilter.entries.forEach { filter ->
            assertEquals(
                filter.name,
                shelf.count(filter::matches),
                LibraryQuery().applyTo(shelf, filter).size,
            )
        }
    }

    @Test
    fun homeTilesOpenLibraryOnTheirFilterEvenWhenTheListIsEmpty() {
        val onlyFinished = listOf(entry("finished", "completed"))
        listOf(LibraryFilter.OnTheGo, LibraryFilter.WantToRead, LibraryFilter.Finished).forEach { filter ->
            val state = BookclubUiState(selectedTab = AppTab.Home)
            val tapped = state.copy(
                product = state.product.copy(library = state.product.library.copy(filter = filter)),
            ).selectingTab(AppTab.Library)
            assertEquals(AppTab.Library, tapped.selectedTab)
            assertEquals(filter, tapped.product.library.filter)
            assertEquals(
                filter == LibraryFilter.Finished,
                LibraryQuery().applyTo(onlyFinished, tapped.product.library.filter).isNotEmpty(),
            )
        }
    }

    @Test
    fun initialFilterNeverStartsOnOnTheGoButKeepsAReaderChoice() {
        assertEquals(LibraryFilter.Reading, preferredLibraryFilter(shelf))
        assertEquals(LibraryFilter.OnTheGo, resolveInitialLibraryFilter(LibraryFilter.OnTheGo, shelf))
        assertEquals(
            LibraryFilter.Finished,
            resolveInitialLibraryFilter(LibraryFilter.OnTheGo, listOf(entry("finished", "completed"))),
        )
    }

    @Test
    fun membersRouteBelongsToItsClubAndKeepsTheClubTab() {
        val route = AppRoute.ClubMembers("club-1")
        assertEquals("club-1", route.clubId)
        assertTrue(route != AppRoute.Club("club-1"))
    }

    @Test
    fun acceptedMemberActionIsPublishedToTheSnapshotAndTheClubsListCount() {
        val clubs = clubsState()
        val blocked = member("m2", state = "blocked")

        val result = clubs.applyingMembershipChange("club-1", "m2", blocked)

        assertEquals("blocked", result.snapshots.getValue("club-1").memberships.first { it.id == "m2" }.state)
        assertEquals(1, result.summaries.getValue("club-1").memberCount)
    }

    @Test
    fun removedMemberLeavesTheSnapshotAndCountAndClearsAPendingLoad() {
        val clubs = clubsState().copy(loadingClubIds = setOf("club-1"))

        val result = clubs.applyingMembershipChange("club-1", "m2", null)

        assertEquals(listOf("m1"), result.snapshots.getValue("club-1").memberships.map { it.id })
        assertEquals(1, result.summaries.getValue("club-1").memberCount)
        assertFalse("club-1" in result.loadingClubIds)
    }

    @Test
    fun memberActionOnAnUncachedClubOnlyClearsTheLoad() {
        val result = ClubsUiState(loadingClubIds = setOf("club-9"))
            .applyingMembershipChange("club-9", "m1", null)
        assertTrue(result.snapshots.isEmpty())
        assertTrue(result.loadingClubIds.isEmpty())
    }

    private fun clubsState(): ClubsUiState {
        val club = Club(id = "club-1", name = "Club")
        val snapshot = ClubSnapshot(
            club = club,
            memberships = listOf(member("m1", state = "active"), member("m2", state = "active")),
            membershipPolicy = null,
            books = emptyList(),
            bookPolicy = null,
            readings = emptyList(),
        )
        return ClubsUiState(
            summaries = mapOf("club-1" to ClubSummary(club, memberCount = 2, bookCount = 0)),
            snapshots = mapOf("club-1" to snapshot),
        )
    }

    private fun member(id: String, state: String) = ClubMembership(id = id, state = state)

    private fun entry(id: String, wireStatus: String?): LibraryBook {
        val book = CatalogBook(id = "catalog-$id", title = id, pageCount = 100)
        return LibraryBook(
            userBook = APIUserBook(id = id, book = book),
            record = wireStatus?.let {
                ReadingRecord(id = "record-$id", userBookId = id, status = it, totalPagesSnapshot = 100, book = book)
            },
            history = emptyList(),
        )
    }
}
