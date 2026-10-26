package com.bookclub.app.ui

import com.bookclub.app.feature.userbook.models.APIBook
import com.bookclub.app.feature.clubs.models.APIClubBook
import com.bookclub.app.feature.clubs.models.APIClubReading
import com.bookclub.app.feature.clubs.services.contract.APISharedReadingRound
import com.bookclub.app.feature.clubs.services.contract.SharedReadingRoundState
import com.bookclub.app.feature.sharedreading.models.SharedReadingDrawPlan
import com.bookclub.app.feature.sharedreading.models.sharedReadingRoundCanStart
import com.bookclub.app.feature.sharedreading.models.sharedReadingDidFinalize
import com.bookclub.app.feature.sharedreading.models.SharedReadingPollSelection
import com.bookclub.app.feature.sharedreading.models.sharedReadingRoundNeedsParticipantSelection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SharedReadingSelectionTest {
    @Test
    fun carouselLandsOnEveryPossibleWinner() {
        val books = (1..5).map { "book-$it" }
        books.forEach { winner ->
            val plan = requireNotNull(SharedReadingDrawPlan.create(books, winner))
            assertTrue(plan.landingIndex > books.size)
            assertEquals(winner, plan.bookID(plan.landingIndex))
            assertEquals(winner, plan.winnerID)
            assertEquals(books[(books.indexOf(winner) + 1) % books.size], plan.bookID(plan.landingIndex + 1))
        }
    }

    @Test
    fun emptyAndSingleBookDrawsNeverInventAnotherCandidate() {
        assertNull(SharedReadingDrawPlan.create(emptyList(), "missing"))
        assertNull(SharedReadingDrawPlan.create(listOf("only"), "missing"))
        val only = requireNotNull(SharedReadingDrawPlan.create(listOf("only"), "only"))
        assertEquals(0, only.landingIndex)
        assertEquals("only", only.winnerID)
    }

    @Test
    fun pollPreviewUsesTheExactStableContractShortlist() {
        val books = (1..5).map { book(it.toString()) }
        val archived = book("archived").copy(state = "archived")
        val candidates = SharedReadingPollSelection.candidates(listOf(archived, books.first()) + books)
        assertEquals(books.take(4).map(APIClubBook::id), candidates.map(APIClubBook::id))
        assertTrue(SharedReadingPollSelection.candidates(emptyList()).isEmpty())
        assertEquals(books.take(1), SharedReadingPollSelection.candidates(books.take(1)))
    }

    @Test
    fun scheduledRoundStartIsAvailableBeforeItsScheduledTime() {
        assertTrue(sharedReadingRoundCanStart(round("2099-09-08T12:00:01Z")))
        assertFalse(sharedReadingRoundCanStart(round("2099-09-08T12:00:00Z").copy(state = SharedReadingRoundState.Active)))
    }

    @Test
    fun participantSelectionRequiresTheViewerPendingReadingInAnActiveRound() {
        val pending = APIClubReading(
            id = "reading-1",
            clubMembershipId = "member-1",
            clubBookId = "book-1",
            sharedReadingRoundId = "round-1",
            lifecycle = "pending",
        )
        val active = round("2099-09-08T12:00:01Z").copy(
            state = SharedReadingRoundState.Active,
            readings = listOf(pending),
        )

        assertTrue(sharedReadingRoundNeedsParticipantSelection(active, "member-1"))
        assertFalse(sharedReadingRoundNeedsParticipantSelection(active, "member-2"))
        assertFalse(
            sharedReadingRoundNeedsParticipantSelection(
                active.copy(state = SharedReadingRoundState.Scheduled),
                "member-1",
            )
        )
        assertFalse(
            sharedReadingRoundNeedsParticipantSelection(
                active.copy(readings = listOf(pending.copy(outcome = "read"))),
                "member-1",
            )
        )
    }

    @Test
    fun sharedReadingCompletionOnlyAppearsForTheFinalizationTransition() {
        assertTrue(sharedReadingDidFinalize(SharedReadingRoundState.Active, SharedReadingRoundState.Finalized))
        assertTrue(sharedReadingDidFinalize(SharedReadingRoundState("future"), SharedReadingRoundState.Finalized))
        assertFalse(sharedReadingDidFinalize(SharedReadingRoundState.Finalized, SharedReadingRoundState.Finalized))
        assertFalse(sharedReadingDidFinalize(SharedReadingRoundState.Scheduled, SharedReadingRoundState.Active))
    }

    private fun book(id: String) = APIClubBook(
        id = id, clubId = "club", state = "available",
        book = APIBook(id = id, title = "A club book", authors = listOf("An author")),
    )

    private fun round(startsAt: String) = APISharedReadingRound(
        id = "round-1",
        clubId = "club",
        clubBookId = "book-1",
        state = SharedReadingRoundState.Scheduled,
        startsAt = startsAt,
        deadlineAt = "2026-10-08T12:00:00Z",
        durationDays = 30,
        readings = emptyList(),
    )
}
