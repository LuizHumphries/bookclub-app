package com.bookclub.app.app

import com.bookclub.app.testsupport.MainDispatcherRule
import org.junit.Rule
import com.bookclub.app.feature.userbook.models.APIBook
import com.bookclub.app.feature.userbook.models.APIReadingRecord
import com.bookclub.app.feature.userbook.models.ReadingStatus
import com.bookclub.app.feature.library.models.*
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.library.models.LibraryFilter
import com.bookclub.app.feature.library.models.LibraryQuery
import com.bookclub.app.feature.userbook.models.APIUserBook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.detail.models.ClubSnapshot
import com.bookclub.app.feature.clubs.services.*
import com.bookclub.app.feature.library.store.*
import com.bookclub.app.feature.home.HomeRoute
import com.bookclub.app.app.navigation.AppShellNavigationState
import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.security.InMemoryCredentialStore
import okhttp3.OkHttpClient
import okhttp3.HttpUrl.Companion.toHttpUrl
import kotlinx.coroutines.runBlocking

class StatCardNavigationTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()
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
            val tapped = AppShellNavigationState()
            tapped.navigate(HomeRoute.Library(filter))
            assertEquals(AppTab.Library, tapped.selectedTab)
            assertEquals(filter, tapped.libraryFilter.value)
            assertTrue(tapped.isLibraryFilterRequested)
            assertEquals(
                filter == LibraryFilter.Finished,
                LibraryQuery().applyTo(onlyFinished, tapped.libraryFilter.value).isNotEmpty(),
            )
        }
    }

    @Test
    fun membersRouteBelongsToItsClubAndKeepsTheClubTab() {
        val route = AppRoute.ClubMembers("club-1")
        assertEquals("club-1", route.clubId)
        assertTrue(route != AppRoute.Club("club-1"))
    }

    @Test
    fun acceptedMemberActionChangesTheCanonicalSnapshotAndItsActiveCount(): Unit = runBlocking {
        val (service, club) = membersFixture()
        val blocked = member("m2", state = "blocked")
        val result = requireNotNull(service.applyMemberChange("club-1", "m2", blocked))
        assertEquals("blocked", result.memberships.first { it.id == "m2" }.state)
        assertEquals(1, result.activeMemberCount)
        val library = LibraryStore(scope = this, clubs = listOf(ClubSummary(club, memberCount = 2)))
        library.updateClubMemberCount("club-1", result.activeMemberCount)
        assertEquals(1, library.clubs.single().memberCount)
    }

    @Test
    fun removedMemberLeavesTheCanonicalSnapshotAndDecrementsItsCount() {
        val (service, _) = membersFixture()
        val result = requireNotNull(service.applyMemberChange("club-1", "m2", null))
        assertEquals(listOf("m1"), result.memberships.map { it.id })
        assertEquals(1, result.activeMemberCount)
        assertEquals(result, service.snapshot("club-1"))
    }

    @Test
    fun aMemberResponseCannotInventAnUncachedClub() {
        val (service, _) = membersFixture()
        assertEquals(null, service.applyMemberChange("club-9", "m1", null))
        assertEquals(null, service.snapshot("club-9"))
    }

    private fun membersFixture(): Pair<ClubService, APIClub> {
        val club = APIClub("club-1", "Club", null, null, ClubState.Open)
        val service = ClubService(ApiClient("http://bookclub.fixture/".toHttpUrl(), OkHttpClient(), InMemoryCredentialStore()))
        service.store(ClubSnapshot(club, listOf(member("m1", "active"), member("m2", "active")), null, books = emptyList(), readings = emptyList()))
        return service to club
    }
    private fun member(id: String, state: String) = APIClubMembership(id, "member", state, createdAt = "created", updatedAt = "updated")

    private fun entry(id: String, wireStatus: String?): LibraryBook {
        val book = APIBook(id = "catalog-$id", title = id, pageCount = 100)
        return LibraryBook(
            userBook = APIUserBook(id = id, book = book),
            record = wireStatus?.let {
                APIReadingRecord(
                    id = "record-$id",
                    userBookId = id,
                    status = ReadingStatus.fromWire(it),
                    totalPagesSnapshot = 100,
                    book = book,
                )
            },
            history = emptyList(),
        )
    }
}
