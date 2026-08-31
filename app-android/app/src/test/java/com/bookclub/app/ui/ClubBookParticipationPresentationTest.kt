package com.bookclub.app.ui

import com.bookclub.app.core.product.ClubReading
import com.bookclub.app.core.product.ReadingStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ClubBookParticipationPresentationTest {
    @Test
    fun collectionCompactsOnlyMultiBookShelvesIntoADeck() {
        assertEquals(ClubBookCollectionPresentation.Empty, clubBookCollectionPresentation(0))
        assertEquals(ClubBookCollectionPresentation.Single, clubBookCollectionPresentation(1))
        assertEquals(ClubBookCollectionPresentation.Deck, clubBookCollectionPresentation(2))
        assertEquals(ClubBookCollectionPresentation.Deck, clubBookCollectionPresentation(7))
    }

    @Test
    fun resolvedClubReadingKeepsItsOutcomeAndNeverOffersASecondClubUse() {
        val expected = mapOf(
            "read" to ClubBookParticipationStatus.Read,
            "abandoned" to ClubBookParticipationStatus.Abandoned,
            "withdrawn" to ClubBookParticipationStatus.Withdrawn,
            "future_outcome" to ClubBookParticipationStatus.UnknownOutcome,
        )

        expected.forEach { (outcome, expectedStatus) ->
            val presentation = clubBookParticipationPresentation(
                bookState = "available",
                activeReading = null,
                latestReading = reading(id = outcome, outcome = outcome),
                personalStatus = ReadingStatus.Completed,
            )

            assertEquals(outcome, expectedStatus, presentation.status)
            assertNull(outcome, presentation.action)
        }
    }

    @Test
    fun activityProjectionKeepsOnlyEachMembersLatestOpenReading() {
        val older = reading(id = "older", bookId = "book-1", startedAt = "2026-08-24T00:00:00Z")
        val newer = reading(id = "newer", bookId = "book-2", startedAt = "2026-08-25T00:00:00Z")
        val resolved = reading(id = "resolved", memberId = "member-2", outcome = "read")

        val projection = latestOpenReadings(listOf(older, resolved, newer))

        assertEquals(1, projection.size)
        assertEquals(newer, projection["member-1"])
    }

    private fun reading(
        id: String,
        memberId: String = "member-1",
        bookId: String = "book-1",
        outcome: String? = null,
        startedAt: String = "2026-08-24T00:00:00Z",
    ) = ClubReading(
        id = id,
        clubMembershipId = memberId,
        clubBookId = bookId,
        outcome = outcome,
        startedAt = startedAt,
    )
}
