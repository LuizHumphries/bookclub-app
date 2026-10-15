package com.bookclub.app.feature.sharedreading.models

internal sealed interface SharedReadingClubBooksPresentation {
    data object Loading : SharedReadingClubBooksPresentation
    data class Selected(val roundId: String, val clubBookId: String) : SharedReadingClubBooksPresentation
    data class Voting(val pollId: String) : SharedReadingClubBooksPresentation
    data object ManagerSelection : SharedReadingClubBooksPresentation
    data object MemberWaiting : SharedReadingClubBooksPresentation
    data object Unavailable : SharedReadingClubBooksPresentation
}
