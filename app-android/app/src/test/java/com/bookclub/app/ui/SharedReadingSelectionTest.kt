package com.bookclub.app.ui

import com.bookclub.app.core.product.catalog.CatalogBook
import com.bookclub.app.core.product.clubs.ClubBook
import com.bookclub.app.core.product.clubs.ClubReading
import com.bookclub.app.core.product.sharedreading.SharedReadingRound
import com.bookclub.app.feature.sharedreading.models.SharedReadingDrawPlan
import com.bookclub.app.feature.sharedreading.models.canStartSharedReadingRound
import com.bookclub.app.feature.sharedreading.models.sharedReadingDidFinalize
import com.bookclub.app.feature.sharedreading.models.sharedReadingPollCandidates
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
            assertEquals(winner, plan.bookIdAt(plan.landingIndex))
            assertEquals(winner, plan.winnerId)
            assertEquals(books[(books.indexOf(winner) + 1) % books.size], plan.bookIdAt(plan.landingIndex + 1))
        }
    }

    @Test
    fun emptyAndSingleBookDrawsNeverInventAnotherCandidate() {
        assertNull(SharedReadingDrawPlan.create(emptyList(), "missing"))
        assertNull(SharedReadingDrawPlan.create(listOf("only"), "missing"))
        val only = requireNotNull(SharedReadingDrawPlan.create(listOf("only"), "only"))
        assertEquals(0, only.landingIndex)
        assertEquals("only", only.winnerId)
    }

    @Test
    fun pollPreviewUsesTheExactStableContractShortlist() {
        val books = (1..5).map { book(it.toString()) }
        val archived = book("archived").copy(state = "archived")
        val candidates = sharedReadingPollCandidates(listOf(archived, books.first()) + books)
        assertEquals(books.take(4).map(ClubBook::id), candidates.map(ClubBook::id))
        assertTrue(sharedReadingPollCandidates(emptyList()).isEmpty())
        assertEquals(books.take(1), sharedReadingPollCandidates(books.take(1)))
    }

    @Test
    fun scheduledRoundStartIsAvailableBeforeItsScheduledTime() {
        assertTrue(canStartSharedReadingRound(round("2099-09-08T12:00:01Z")))
        assertFalse(canStartSharedReadingRound(round("2099-09-08T12:00:00Z").copy(state = "active")))
    }

    @Test
    fun participantSelectionRequiresTheViewerPendingReadingInAnActiveRound() {
        val pending = ClubReading(
            id = "reading-1",
            clubMembershipId = "member-1",
            clubBookId = "book-1",
            sharedReadingRoundId = "round-1",
            lifecycle = "pending",
        )
        val active = round("2099-09-08T12:00:01Z").copy(
            state = "active",
            readings = listOf(pending),
        )

        assertTrue(sharedReadingRoundNeedsParticipantSelection(active, "member-1"))
        assertFalse(sharedReadingRoundNeedsParticipantSelection(active, "member-2"))
        assertFalse(
            sharedReadingRoundNeedsParticipantSelection(
                active.copy(state = "scheduled"),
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
        assertTrue(sharedReadingDidFinalize("active", "finalized"))
        assertTrue(sharedReadingDidFinalize("future", "finalized"))
        assertFalse(sharedReadingDidFinalize("finalized", "finalized"))
        assertFalse(sharedReadingDidFinalize("scheduled", "active"))
    }

    private fun book(id: String) = ClubBook(
        id = id, clubId = "club", state = "available",
        book = CatalogBook(id = id, title = "A club book", authors = listOf("An author")),
    )

    private fun round(startsAt: String) = SharedReadingRound(
        id = "round-1",
        clubId = "club",
        clubBookId = "book-1",
        state = "scheduled",
        startsAt = startsAt,
        deadlineAt = "2026-10-08T12:00:00Z",
        durationDays = 30,
    )
}
