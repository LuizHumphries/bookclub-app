package com.bookclub.app.ui

import com.bookclub.app.core.product.sharedreading.SharedReadingPoll
import com.bookclub.app.core.product.sharedreading.SharedReadingPollOption
import com.bookclub.app.core.product.sharedreading.SharedReadingRound
import com.bookclub.app.feature.sharedreading.models.SharedReadingClubBooksPresentation
import com.bookclub.app.feature.sharedreading.models.sharedReadingClubBooksPresentation
import org.junit.Assert.assertEquals
import org.junit.Test

class SharedReadingClubBooksPresentationTest {
    @Test
    fun activeSelectionWinsOverAScheduledRoundAndOpenPoll() {
        val scheduled = round("round-scheduled", "book-scheduled", "scheduled")
        val active = round("round-active", "book-active", "active")

        assertEquals(
            SharedReadingClubBooksPresentation.Selected("round-active", "book-active"),
            sharedReadingClubBooksPresentation(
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
            sharedReadingClubBooksPresentation(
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
            sharedReadingClubBooksPresentation(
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
            sharedReadingClubBooksPresentation(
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
            sharedReadingClubBooksPresentation(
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
            sharedReadingClubBooksPresentation(
                rounds = emptyList(),
                polls = emptyList(),
                canManage = true,
                hasLoaded = false,
                isLoading = false,
                hasError = true,
            ),
        )
    }

    private fun round(id: String, bookId: String, state: String) = SharedReadingRound(
        id = id,
        clubId = "club-1",
        clubBookId = bookId,
        state = state,
        startsAt = "2026-09-01T18:00:00Z",
        deadlineAt = "2026-10-01T18:00:00Z",
        durationDays = 30,
    )

    private fun poll() = SharedReadingPoll(
        id = "poll-1",
        clubId = "club-1",
        state = "open",
        options = listOf(
            SharedReadingPollOption("book-1", 1),
            SharedReadingPollOption("book-2", 0),
        ),
        totalVotes = 1,
        viewerVoteClubBookId = "book-1",
        createdAt = "2026-09-01T18:00:00Z",
    )
}
