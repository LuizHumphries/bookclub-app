package com.bookclub.app.ui

import com.bookclub.app.feature.userbook.models.APIBook
import com.bookclub.app.feature.userbook.models.ReadingStatus
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.books.models.*
import com.bookclub.app.feature.clubs.detail.models.ClubLeaderboardProjection
import com.bookclub.app.ui.theme.BookclubBookDeck
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClubBookParticipationPresentationTest {
    @Test
    fun collectionCompactsOnlyMultiBookShelvesIntoADeck() {
        assertEquals(ClubBookCollectionPresentation.Empty, ClubBookCollectionPresentation.resolve(0))
        assertEquals(ClubBookCollectionPresentation.Single, ClubBookCollectionPresentation.resolve(1))
        assertEquals(ClubBookCollectionPresentation.Deck, ClubBookCollectionPresentation.resolve(2))
        assertEquals(ClubBookCollectionPresentation.Deck, ClubBookCollectionPresentation.resolve(7))
    }

    @Test
    fun deckAssignsEveryBookAVisibleFanSlot() {
        (2..9).forEach { count ->
            val offsets = (0 until count).map { BookclubBookDeck.horizontalOffset(it, count) }
            assertEquals("Expected $count distinct cover slots", count, offsets.toSet().size)
        }
    }

    @Test
    fun deckUsesSymmetricEvenAndOddEmphasis() {
        assertDeckScales(2, listOf(0.9f, 0.9f))
        assertDeckScales(3, listOf(0.9f, 1f, 0.9f))
        assertDeckScales(4, listOf(0.9f, 0.95f, 0.95f, 0.9f))
        assertDeckScales(5, listOf(0.9f, 0.95f, 1f, 0.95f, 0.9f))
        assertDeckRotations(2, listOf(-6f, 6f))
        assertDeckRotations(3, listOf(-6f, 0f, 6f))
        assertDeckRotations(4, listOf(-8f, -4f, 4f, 8f))
        assertDeckRotations(5, listOf(-6f, -3f, 0f, 3f, 6f))
    }

    private fun assertDeckScales(count: Int, expected: List<Float>) {
        expected.forEachIndexed { index, expectedScale ->
            assertEquals(expectedScale, BookclubBookDeck.scale(index, count), 0.001f)
        }
    }

    private fun assertDeckRotations(count: Int, expected: List<Float>) {
        expected.forEachIndexed { index, expectedRotation ->
            assertEquals(expectedRotation, BookclubBookDeck.rotation(index, count), 0.001f)
        }
    }

    @Test
    fun resolvedClubReadingKeepsItsOutcomeAndNeverOffersASecondClubUse() {
        val expected = mapOf(
            "read" to ClubBookParticipationPresentation.Status.Read,
            "abandoned" to ClubBookParticipationPresentation.Status.Abandoned,
            "withdrawn" to ClubBookParticipationPresentation.Status.Withdrawn,
            "future_outcome" to ClubBookParticipationPresentation.Status.UnknownOutcome,
        )

        expected.forEach { (outcome, expectedStatus) ->
            val presentation = ClubBookParticipationPresentation.resolve(
                bookState = ClubBookState.Available,
                activeReading = null,
                latestReading = reading(id = outcome, outcome = outcome),
                personalStatus = ReadingStatus.completed,
            )

            assertEquals(outcome, expectedStatus, presentation.status)
            assertNull(outcome, presentation.action)
        }
    }

    @Test
    fun pastReadIsTerminalAndNeverOffersClubParticipation() {
        val presentation = ClubBookParticipationPresentation.resolve(
            bookState = ClubBookState.PastRead,
            activeReading = reading(id = "stale-active"),
            latestReading = reading(id = "latest"),
            personalStatus = ReadingStatus.reading,
        )

        assertEquals(ClubBookParticipationPresentation.Status.PastRead, presentation.status)
        assertNull(presentation.action)
    }

    @Test
    fun activityProjectionKeepsOnlyEachMembersLatestOpenReading() {
        val older = reading(id = "older", bookId = "book-1", startedAt = "2026-08-24T00:00:00Z")
        val newer = reading(id = "newer", bookId = "book-2", startedAt = "2026-08-25T00:00:00Z")
        val resolved = reading(id = "resolved", memberId = "member-2", outcome = "read")

        val projection = latestOpenClubReadingsByMembership(listOf(older, resolved, newer))

        assertEquals(1, projection.size)
        assertEquals(newer, projection["member-1"])
    }

    @Test
    fun suspendedReadingsDoNotAppearAsCurrentActivity() {
        val active = reading(id = "active", memberId = "member-1")
        val suspended = reading(
            id = "suspended",
            memberId = "member-2",
            lifecycle = "suspended",
        )

        val projection = latestOpenClubReadingsByMembership(listOf(active, suspended))

        assertEquals(setOf("member-1"), projection.keys)
        assertEquals(active, projection["member-1"])
    }

    @Test
    fun suspendedFreeChoiceReadingIsPausedAndResumable() {
        val suspended = reading(id = "suspended", lifecycle = "suspended")

        val presentation = ClubBookParticipationPresentation.resolve(
            bookState = ClubBookState.Available,
            activeReading = null,
            latestReading = suspended,
            personalStatus = ReadingStatus.paused,
        )

        assertEquals(ClubBookParticipationPresentation.Status.Paused, presentation.status)
        assertEquals(ClubBookParticipationPresentation.Action.Resume, presentation.action)
    }

    @Test
    fun pendingReadingIsDistinctFromNotStartedAndHasNoStartAction() {
        val pending = ClubBookParticipationPresentation.resolve(
            bookState = ClubBookState.Available,
            activeReading = null,
            latestReading = reading(id = "pending", lifecycle = "pending"),
            personalStatus = null,
        )

        assertEquals(ClubBookParticipationPresentation.Status.Pending, pending.status)
        assertNull(pending.action)
    }

    @Test
    fun leaderboardOffersEveryClubBookAsFilter() {
        val books = listOf(clubBook("book-1"), clubBook("book-2"))
        val memberships = listOf(
            membership("member-1"),
            membership("member-2"),
            membership("member-blocked", state = "blocked"),
        )
        val projection = ClubLeaderboardProjection.resolve(
            books = books,
            readings = listOf(reading(id = "reading-1", bookId = "book-1")),
            memberships = memberships,
            scope = null,
        )
        val inactiveBookProjection = ClubLeaderboardProjection.resolve(
            books = books,
            readings = listOf(reading(id = "reading-1", bookId = "book-1")),
            memberships = memberships,
            scope = "book-2",
        )
        val noActiveReadersProjection = ClubLeaderboardProjection.resolve(
            books = books,
            readings = emptyList(),
            memberships = memberships,
            scope = null,
        )

        assertEquals(books.map(APIClubBook::id), projection.scopes.map(APIClubBook::id))
        assertTrue(projection.hasActiveReaders)
        assertEquals(1, projection.displayedRank(0))
        assertEquals(books.map(APIClubBook::id), inactiveBookProjection.scopes.map(APIClubBook::id))
        assertEquals(listOf("member-1", "member-2"), inactiveBookProjection.rows.map(ClubLeaderboardProjection.Row::id))
        assertEquals(listOf(0L, 0L), inactiveBookProjection.rows.map(ClubLeaderboardProjection.Row::pages))
        assertFalse(inactiveBookProjection.hasActiveReaders)
        assertEquals(listOf(0, 0), inactiveBookProjection.rows.indices.map(inactiveBookProjection::displayedRank))
        assertEquals(books.map(APIClubBook::id), noActiveReadersProjection.scopes.map(APIClubBook::id))
        assertEquals(listOf("member-1", "member-2"), noActiveReadersProjection.rows.map(ClubLeaderboardProjection.Row::id))
        assertEquals(listOf(0L, 0L), noActiveReadersProjection.rows.map(ClubLeaderboardProjection.Row::pages))
        assertFalse(noActiveReadersProjection.hasActiveReaders)
        assertEquals(listOf(0, 0), noActiveReadersProjection.rows.indices.map(noActiveReadersProjection::displayedRank))
    }

    private fun clubBook(id: String) = APIClubBook(
        id = id,
        clubId = "club-1",
        state = "available",
        book = APIBook(id = id, title = "Book $id"),
    )

    private fun membership(id: String, state: String = "active") = APIClubMembership(
        id = id,
        state = state, role = "member", createdAt = "created", updatedAt = "updated",
    )

    private fun reading(
        id: String,
        memberId: String = "member-1",
        bookId: String = "book-1",
        outcome: String? = null,
        lifecycle: String = "active",
        startedAt: String = "2026-08-24T00:00:00Z",
        trackedPages: Long? = 24,
    ) = APIClubReading(
        id = id,
        clubMembershipId = memberId,
        clubBookId = bookId,
        lifecycle = lifecycle,
        outcome = outcome,
        startedAt = startedAt,
        trackedPages = trackedPages,
    )
}
