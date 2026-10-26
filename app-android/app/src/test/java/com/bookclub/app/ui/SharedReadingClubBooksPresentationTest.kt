package com.bookclub.app.ui

import com.bookclub.app.feature.clubs.services.contract.APISharedReadingPoll
import com.bookclub.app.feature.clubs.services.contract.APISharedReadingPollOption
import com.bookclub.app.feature.clubs.services.contract.APISharedReadingRound
import com.bookclub.app.feature.clubs.books.models.SharedReadingClubBooksPresentation
import org.junit.Assert.assertEquals
import org.junit.Test
import com.bookclub.app.feature.clubs.services.contract.SharedReadingRoundState
import com.bookclub.app.feature.clubs.services.contract.SharedReadingPollState

class SharedReadingClubBooksPresentationTest {
    @Test
    fun activeSelectionWinsOverAScheduledRoundAndOpenPoll() {
        val scheduled = round("round-scheduled", "book-scheduled", "scheduled")
        val active = round("round-active", "book-active", "active")

        assertEquals(
            SharedReadingClubBooksPresentation.Selected("round-active", "book-active"),
            SharedReadingClubBooksPresentation.resolve(
                rounds = listOf(scheduled, active),
                polls = listOf(poll()),
                canManage = false,
                hasLoaded = true,
                isLoading = false,
                hasError = false,
            ),
        )
    }

    @Test
    fun openPollAndEmptySelectionStatesRespectTheViewerRole() {
        assertEquals(
            SharedReadingClubBooksPresentation.Voting("poll-1"),
            SharedReadingClubBooksPresentation.resolve(
                rounds = emptyList(),
                polls = listOf(poll()),
                canManage = false,
                hasLoaded = true,
                isLoading = false,
                hasError = false,
            ),
        )
        assertEquals(
            SharedReadingClubBooksPresentation.ManagerSelection,
            SharedReadingClubBooksPresentation.resolve(
                rounds = emptyList(),
                polls = emptyList(),
                canManage = true,
                hasLoaded = true,
                isLoading = false,
                hasError = false,
            ),
        )
        assertEquals(
            SharedReadingClubBooksPresentation.MemberWaiting,
            SharedReadingClubBooksPresentation.resolve(
                rounds = emptyList(),
                polls = emptyList(),
                canManage = false,
                hasLoaded = true,
                isLoading = false,
                hasError = false,
            ),
        )
    }

    @Test
    fun unresolvedStateLoadsThenFailsClosed() {
        assertEquals(
            SharedReadingClubBooksPresentation.Loading,
            SharedReadingClubBooksPresentation.resolve(
                rounds = emptyList(),
                polls = emptyList(),
                canManage = true,
                hasLoaded = false,
                isLoading = true,
                hasError = false,
            ),
        )
        assertEquals(
            SharedReadingClubBooksPresentation.Unavailable,
            SharedReadingClubBooksPresentation.resolve(
                rounds = emptyList(),
                polls = emptyList(),
                canManage = true,
                hasLoaded = false,
                isLoading = false,
                hasError = true,
            ),
        )
    }

    private fun round(id: String, bookId: String, state: String) = APISharedReadingRound(
        id = id,
        clubId = "club-1",
        clubBookId = bookId,
        state = SharedReadingRoundState(state),
        startsAt = "2026-09-01T18:00:00Z",
        deadlineAt = "2026-10-01T18:00:00Z",
        durationDays = 30, lateJoinPolicySnapshot = null, startedAt = null, finalizedAt = null, readings = emptyList(),
    )

    private fun poll() = APISharedReadingPoll(
        id = "poll-1",
        clubId = "club-1",
        state = SharedReadingPollState.Open, selectedClubBookId = null, closedAt = null,
        options = listOf(
            APISharedReadingPollOption("book-1", 1),
            APISharedReadingPollOption("book-2", 0),
        ),
        totalVotes = 1,
        viewerVoteClubBookId = "book-1",
        createdAt = "2026-09-01T18:00:00Z",
    )
}
