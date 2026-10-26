package com.bookclub.app.feature.home.components

import com.bookclub.app.feature.clubs.models.ClubSummary
import com.bookclub.app.feature.clubs.models.ClubState

internal sealed interface HomeClubCardContent {
    data class Closed(val canReopen: Boolean) : HomeClubCardContent
    data object Reading : HomeClubCardContent
    data object NoBook : HomeClubCardContent
    companion object {
        fun resolve(club: ClubSummary): HomeClubCardContent = when {
            club.state == ClubState.Closed -> Closed(club.canReopen)
            club.reading == null -> NoBook
            else -> Reading
        }
    }
}
