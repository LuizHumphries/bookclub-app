package com.bookclub.app.ui

import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.core.product.clubs.ClubMembership
import com.bookclub.app.core.product.catalog.CatalogBook
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.core.product.userbook.ReadingRecord
import com.bookclub.app.core.product.userbook.ReadingStatus
import com.bookclub.app.core.product.userbook.UserBook
import com.bookclub.app.feature.home.HomeClubCardContent
import com.bookclub.app.feature.home.homeClubCardPresentation
import com.bookclub.app.feature.home.homeReadingEntries
import com.bookclub.app.feature.home.reconcileHomeSelection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeClubCardPresentationTest {
    @Test
    fun homeReadingProjectionKeepsReadingGroupThenPausedThenOneWantToRead() {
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
            homeReadingEntries(entries).map(LibraryEntry::id),
        )
        assertEquals(
            listOf("paused-1"),
            homeReadingEntries(entries.filter { it.status != ReadingStatus.Reading }).map(LibraryEntry::id),
        )
        assertEquals(
            listOf("want-1"),
            homeReadingEntries(entries.filter { it.status == null }).map(LibraryEntry::id),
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

        assertEquals(HomeClubCardContent.Closed, homeClubCardPresentation(owner, hasBook = true).content)
        assertEquals(HomeClubCardContent.Closed, homeClubCardPresentation(member, hasBook = false).content)
        assertTrue(homeClubCardPresentation(owner, hasBook = true).canReopen)
        assertFalse(homeClubCardPresentation(member, hasBook = false).canReopen)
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

        assertFalse(homeClubCardPresentation(ownerWithoutAction, hasBook = false).canReopen)
        assertFalse(homeClubCardPresentation(blockedOwner, hasBook = false).canReopen)
    }

    @Test
    fun openStateDistinguishesARealBookFromTheTextOnlyEmptyState() {
        val open = club(state = "open", role = "member")

        assertEquals(HomeClubCardContent.Reading, homeClubCardPresentation(open, hasBook = true).content)
        assertEquals(HomeClubCardContent.NoBook, homeClubCardPresentation(open, hasBook = false).content)
    }

    private fun club(
        state: String,
        role: String,
        membershipState: String = "active",
        actions: List<String> = emptyList(),
    ) = Club(
        id = "club-1",
        name = "After Hours",
        state = state,
        viewerMembership = ClubMembership(
            id = "membership-1",
            role = role,
            state = membershipState,
        ),
        availableActions = actions,
    )

    private fun entry(id: String, status: String?): LibraryEntry {
        val book = CatalogBook(id = "catalog-$id", title = id, pageCount = 100)
        val record = status?.let {
            ReadingRecord(
                id = "record-$id",
                userBookId = id,
                status = it,
                totalPagesSnapshot = 100,
                book = book,
            )
        }
        return LibraryEntry(
            userBook = UserBook(id = id, book = book),
            currentRecord = record,
            history = emptyList(),
        )
    }
}
