package com.bookclub.app.ui

import com.bookclub.app.core.product.catalog.CatalogBook
import com.bookclub.app.core.product.clubs.ClubBook
import com.bookclub.app.core.product.clubs.ClubMembership
import com.bookclub.app.core.product.clubs.ClubReading
import com.bookclub.app.core.product.userbook.ReadingStatus
import com.bookclub.app.feature.clubs.detail.models.ClubBookParticipationAction
import com.bookclub.app.feature.clubs.detail.models.ClubBookParticipationStatus
import com.bookclub.app.feature.clubs.detail.models.ClubLeaderboardRow
import com.bookclub.app.feature.clubs.detail.models.clubLeaderboardProjection
import com.bookclub.app.feature.clubs.detail.models.latestOpenReadings
import com.bookclub.app.feature.sharedreading.models.ClubBookCollectionPresentation
import com.bookclub.app.feature.sharedreading.models.clubBookCollectionPresentation
import com.bookclub.app.feature.sharedreading.models.clubBookParticipationPresentation
import com.bookclub.app.ui.theme.BookclubBookDeck
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
    fun pastReadIsTerminalAndNeverOffersClubParticipation() {
        val presentation = clubBookParticipationPresentation(
            bookState = "past_read",
            activeReading = reading(id = "stale-active"),
            latestReading = reading(id = "latest"),
            personalStatus = ReadingStatus.Reading,
        )

        assertEquals(ClubBookParticipationStatus.PastRead, presentation.status)
        assertNull(presentation.action)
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

    @Test
    fun suspendedReadingsDoNotAppearAsCurrentActivity() {
        val active = reading(id = "active", memberId = "member-1")
        val suspended = reading(
            id = "suspended",
            memberId = "member-2",
            lifecycle = "suspended",
        )

        val projection = latestOpenReadings(listOf(active, suspended))

        assertEquals(setOf("member-1"), projection.keys)
        assertEquals(active, projection["member-1"])
    }

    @Test
    fun suspendedFreeChoiceReadingIsPausedAndResumable() {
        val suspended = reading(id = "suspended", lifecycle = "suspended")

        val presentation = clubBookParticipationPresentation(
            bookState = "available",
            activeReading = null,
            latestReading = suspended,
            personalStatus = ReadingStatus.Paused,
        )

        assertEquals(ClubBookParticipationStatus.Paused, presentation.status)
        assertEquals(ClubBookParticipationAction.Resume, presentation.action)
    }

    @Test
    fun pendingReadingIsDistinctFromNotStartedAndHasNoStartAction() {
        val pending = clubBookParticipationPresentation(
            bookState = "available",
            activeReading = null,
            latestReading = reading(id = "pending", lifecycle = "pending"),
            personalStatus = null,
        )

        assertEquals(ClubBookParticipationStatus.Pending, pending.status)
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
        val projection = clubLeaderboardProjection(
            books = books,
            readings = listOf(reading(id = "reading-1", bookId = "book-1")),
            memberships = memberships,
            scope = null,
        )
        val inactiveBookProjection = clubLeaderboardProjection(
            books = books,
            readings = listOf(reading(id = "reading-1", bookId = "book-1")),
            memberships = memberships,
            scope = "book-2",
        )
        val noActiveReadersProjection = clubLeaderboardProjection(
            books = books,
            readings = emptyList(),
            memberships = memberships,
            scope = null,
        )

        assertEquals(books.map(ClubBook::id), projection.scopes.map(ClubBook::id))
        assertTrue(projection.hasActiveReaders)
        assertEquals(1, projection.displayedRank(0))
        assertEquals(books.map(ClubBook::id), inactiveBookProjection.scopes.map(ClubBook::id))
        assertEquals(listOf("member-1", "member-2"), inactiveBookProjection.rows.map(ClubLeaderboardRow::membershipId))
        assertEquals(listOf(0, 0), inactiveBookProjection.rows.map(ClubLeaderboardRow::pages))
        assertFalse(inactiveBookProjection.hasActiveReaders)
        assertEquals(listOf(0, 0), inactiveBookProjection.rows.indices.map(inactiveBookProjection::displayedRank))
        assertEquals(books.map(ClubBook::id), noActiveReadersProjection.scopes.map(ClubBook::id))
        assertEquals(listOf("member-1", "member-2"), noActiveReadersProjection.rows.map(ClubLeaderboardRow::membershipId))
        assertEquals(listOf(0, 0), noActiveReadersProjection.rows.map(ClubLeaderboardRow::pages))
        assertFalse(noActiveReadersProjection.hasActiveReaders)
        assertEquals(listOf(0, 0), noActiveReadersProjection.rows.indices.map(noActiveReadersProjection::displayedRank))
    }

    private fun clubBook(id: String) = ClubBook(
        id = id,
        clubId = "club-1",
        state = "available",
        book = CatalogBook(id = id, title = "Book $id"),
    )

    private fun membership(id: String, state: String = "active") = ClubMembership(
        id = id,
        state = state,
    )

    private fun reading(
        id: String,
        memberId: String = "member-1",
        bookId: String = "book-1",
        outcome: String? = null,
        lifecycle: String = "active",
        startedAt: String = "2026-08-24T00:00:00Z",
        trackedPages: Int? = 24,
    ) = ClubReading(
        id = id,
        clubMembershipId = memberId,
        clubBookId = bookId,
        lifecycle = lifecycle,
        outcome = outcome,
        startedAt = startedAt,
        trackedPages = trackedPages,
    )
}
