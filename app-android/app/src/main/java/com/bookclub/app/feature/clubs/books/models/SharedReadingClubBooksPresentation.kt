package com.bookclub.app.feature.clubs.books.models

import com.bookclub.app.feature.clubs.services.contract.*

internal sealed interface SharedReadingClubBooksPresentation {
    data object Loading : SharedReadingClubBooksPresentation
    data class Selected(val roundID: String, val clubBookID: String) : SharedReadingClubBooksPresentation
    data class Voting(val pollID: String) : SharedReadingClubBooksPresentation
    data object ManagerSelection : SharedReadingClubBooksPresentation
    data object MemberWaiting : SharedReadingClubBooksPresentation
    data object Unavailable : SharedReadingClubBooksPresentation

    companion object {
        fun currentRound(rounds: List<APISharedReadingRound>): APISharedReadingRound? =
            rounds.firstOrNull { it.state == SharedReadingRoundState.Active }
                ?: rounds.firstOrNull { it.state == SharedReadingRoundState.Scheduled }
                ?: rounds.firstOrNull { !it.state.isKnown }
        fun openPoll(polls: List<APISharedReadingPoll>): APISharedReadingPoll? = polls.firstOrNull { it.state == SharedReadingPollState.Open }
        fun resolve(rounds: List<APISharedReadingRound>, polls: List<APISharedReadingPoll>, canManage: Boolean,
            hasLoaded: Boolean, isLoading: Boolean, hasError: Boolean): SharedReadingClubBooksPresentation {
            currentRound(rounds)?.let { return Selected(it.id, it.clubBookId) }
            openPoll(polls)?.let { return Voting(it.id) }
            if (!hasLoaded && isLoading) return Loading
            if (!hasLoaded || hasError) return Unavailable
            return if (canManage) ManagerSelection else MemberWaiting
        }
    }
}
