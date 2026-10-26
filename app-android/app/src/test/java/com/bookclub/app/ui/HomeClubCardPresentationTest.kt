package com.bookclub.app.ui

import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.services.contract.ClubAction
import com.bookclub.app.feature.library.models.BookSummary
import com.bookclub.app.feature.library.store.*
import kotlinx.coroutines.runBlocking
import com.bookclub.app.feature.userbook.models.APIBook
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.userbook.models.APIReadingRecord
import com.bookclub.app.feature.userbook.models.ReadingStatus
import com.bookclub.app.feature.userbook.models.APIUserBook
import com.bookclub.app.feature.home.components.HomeClubCardContent
import com.bookclub.app.feature.home.components.reconcileHomeSelection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeClubCardPresentationTest {
    @Test
    fun homeReadingProjectionKeepsReadingGroupThenPausedThenOneWantToRead(): Unit = runBlocking {
        fun projected(books: List<LibraryBook>) = LibraryStore(scope = this, books = books).homeReadings
        val entries = listOf(
            entry("reading-1", "reading"),
            entry("reading-2", "reading"),
            entry("paused-1", "paused"),
            entry("finished", "completed"),
            entry("want-1", null),
            entry("want-2", null),
        )

        assertEquals(
            listOf("reading-1", "reading-2"),
            projected(entries).map(LibraryBook::id),
        )
        assertEquals(
            listOf("paused-1"),
            projected(entries.filter { it.status != ReadingStatus.reading }).map(LibraryBook::id),
        )
        assertEquals(
            listOf("want-1"),
            projected(entries.filter { it.status == null }).map(LibraryBook::id),
        )
    }

    @Test
    fun homeSelectionStaysOnStableIDAcrossReorderAndFallsBackAfterRemoval() {
        assertEquals("reading-2", reconcileHomeSelection(listOf("reading-1", "reading-2"), "reading-2"))
        assertEquals("reading-2", reconcileHomeSelection(listOf("reading-2", "reading-1"), "reading-2"))
        assertEquals("reading-1", reconcileHomeSelection(listOf("reading-1"), "reading-2"))
        assertEquals(null, reconcileHomeSelection(emptyList(), "reading-2"))
    }

    @Test
    fun closedStateAlwaysReplacesBookOrEmptyPresentationWithTheLock() {
        val owner = club(state = "closed", role = "owner", actions = listOf("reopen_club"))
        val member = club(state = "closed", role = "member", actions = listOf("reopen_club"))

        assertEquals(HomeClubCardContent.Closed(true), HomeClubCardContent.resolve(owner))
        assertEquals(HomeClubCardContent.Closed(false), HomeClubCardContent.resolve(member))
        assertTrue((HomeClubCardContent.resolve(owner) as HomeClubCardContent.Closed).canReopen)
        assertFalse((HomeClubCardContent.resolve(member) as HomeClubCardContent.Closed).canReopen)
    }

    @Test
    fun reopenRequiresAnActiveOwnerAndTheExactServerAction() {
        val ownerWithoutAction = club(state = "closed", role = "owner")
        val blockedOwner = club(
            state = "closed",
            role = "owner",
            membershipState = "blocked",
            actions = listOf("reopen_club"),
        )

        assertFalse((HomeClubCardContent.resolve(ownerWithoutAction) as HomeClubCardContent.Closed).canReopen)
        assertFalse((HomeClubCardContent.resolve(blockedOwner) as HomeClubCardContent.Closed).canReopen)
    }

    @Test
    fun openStateDistinguishesARealBookFromTheTextOnlyEmptyState() {
        val open = club(state = "open", role = "member")

        val readingClub = club(state = "open", role = "member", reading = ClubReading(BookSummary("book", "Title", "Author", null, 100), 100, 0))
        assertEquals(HomeClubCardContent.Reading, HomeClubCardContent.resolve(readingClub))
        assertEquals(HomeClubCardContent.NoBook, HomeClubCardContent.resolve(open))
    }

    private fun club(
        state: String,
        role: String,
        membershipState: String = "active",
        actions: List<String> = emptyList(),
        reading: ClubReading? = null,
    ) = ClubSummary(APIClub(
        id = "club-1",
        name = "After Hours",
        description = null, avatarPreset = null,
        state = if (state == "closed") ClubState.Closed else ClubState.Open,
        viewerMembership = APIClubMembership(
            id = "membership-1",
            role = role,
            state = membershipState, createdAt = "2026-01-01T00:00:00Z", updatedAt = "2026-01-01T00:00:00Z",
        ),
        availableActions = actions.map(::ClubAction),
    ), reading = reading)

    private fun entry(id: String, status: String?): LibraryBook {
        val book = APIBook(id = "catalog-$id", title = id, pageCount = 100)
        val record = status?.let {
            APIReadingRecord(
                id = "record-$id",
                userBookId = id,
                status = ReadingStatus.fromWire(it),
                totalPagesSnapshot = 100,
                book = book,
            )
        }
        return LibraryBook(
            userBook = APIUserBook(id = id, book = book),
            record = record,
            history = emptyList(),
        )
    }
}
