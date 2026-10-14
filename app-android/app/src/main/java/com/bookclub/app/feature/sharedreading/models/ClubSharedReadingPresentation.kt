package com.bookclub.app.feature.sharedreading.models

import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubReading
import com.bookclub.app.core.product.sharedreading.SharedReadingPoll
import com.bookclub.app.core.product.sharedreading.SharedReadingRound
import com.bookclub.app.core.product.userbook.ReadingStatus
import com.bookclub.app.feature.clubs.detail.models.ClubBookParticipationAction
import com.bookclub.app.feature.clubs.detail.models.ClubBookParticipationStatus

internal fun currentSharedReadingRound(rounds: List<SharedReadingRound>): SharedReadingRound? =
    rounds.firstOrNull { it.state == "active" }
        ?: rounds.firstOrNull { it.state == "scheduled" }
        ?: rounds.firstOrNull { it.state !in setOf("active", "scheduled", "finalized") }

internal fun openSharedReadingPoll(polls: List<SharedReadingPoll>): SharedReadingPoll? =
    polls.firstOrNull { it.state == "open" }

internal fun sharedReadingClubBooksPresentation(
    rounds: List<SharedReadingRound>,
    polls: List<SharedReadingPoll>,
    canManage: Boolean,
    hasLoaded: Boolean,
    isLoading: Boolean,
    hasError: Boolean,
): SharedReadingClubBooksPresentation {
    currentSharedReadingRound(rounds)?.let {
        return SharedReadingClubBooksPresentation.Selected(it.id, it.clubBookId)
    }
    openSharedReadingPoll(polls)?.let {
        return SharedReadingClubBooksPresentation.Voting(it.id)
    }
    if (!hasLoaded && isLoading) return SharedReadingClubBooksPresentation.Loading
    if (!hasLoaded || hasError) return SharedReadingClubBooksPresentation.Unavailable
    return if (canManage) {
        SharedReadingClubBooksPresentation.ManagerSelection
    } else {
        SharedReadingClubBooksPresentation.MemberWaiting
    }
}

internal fun clubBookCollectionPresentation(bookCount: Int): ClubBookCollectionPresentation =
    when {
        bookCount < 1 -> ClubBookCollectionPresentation.Empty
        bookCount == 1 -> ClubBookCollectionPresentation.Single
        else -> ClubBookCollectionPresentation.Deck
    }

internal fun clubBookParticipationPresentation(
    bookState: String,
    activeReading: ClubReading?,
    latestReading: ClubReading?,
    personalStatus: ReadingStatus?,
): ClubBookParticipationPresentation {
    if (bookState == "archived") {
        return ClubBookParticipationPresentation(ClubBookParticipationStatus.Archived, null)
    }
    if (bookState == "past_read") {
        return ClubBookParticipationPresentation(ClubBookParticipationStatus.PastRead, null)
    }
    if (bookState != "available") {
        return ClubBookParticipationPresentation(ClubBookParticipationStatus.Unavailable, null)
    }
    if (activeReading != null) {
        return ClubBookParticipationPresentation(
            if (personalStatus == ReadingStatus.Paused) {
                ClubBookParticipationStatus.Paused
            } else {
                ClubBookParticipationStatus.Reading
            },
            null,
        )
    }
    if (latestReading == null) {
        return ClubBookParticipationPresentation(
            ClubBookParticipationStatus.NotStarted,
            ClubBookParticipationAction.Start,
        )
    }
    val status = when (latestReading.outcome) {
        null -> when (latestReading.lifecycle) {
            "suspended" -> return ClubBookParticipationPresentation(
                ClubBookParticipationStatus.Paused,
                ClubBookParticipationAction.Resume,
            )
            "pending" -> return ClubBookParticipationPresentation(
                ClubBookParticipationStatus.Pending,
                null,
            )
            else -> if (personalStatus == ReadingStatus.Paused) {
                ClubBookParticipationStatus.Paused
            } else {
                ClubBookParticipationStatus.Reading
            }
        }
        "read" -> ClubBookParticipationStatus.Read
        "abandoned" -> ClubBookParticipationStatus.Abandoned
        "withdrawn" -> ClubBookParticipationStatus.Withdrawn
        else -> ClubBookParticipationStatus.UnknownOutcome
    }
    return ClubBookParticipationPresentation(status, null)
}

internal fun sharedReadingVoteCount(
    copy: ProductCopy,
    language: ProductLanguage,
    count: Int,
): String = copy.text(
    "sharedReadingPollVoteCount",
    language,
    variant = if (count == 1) 1 else 2,
    parameters = mapOf("count" to count.toString()),
)
