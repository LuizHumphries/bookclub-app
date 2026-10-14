package com.bookclub.app.feature.home

import com.bookclub.app.core.product.clubs.Club

internal enum class HomeClubCardContent {
    Closed,
    Reading,
    NoBook,
}

internal data class HomeClubCardPresentation(
    val content: HomeClubCardContent,
    val canReopen: Boolean,
)

internal fun canReopenClub(club: Club): Boolean {
    val viewer = club.viewerMembership
    return club.state == "closed" && viewer?.role == "owner" && viewer.state == "active" &&
        "reopen_club" in club.availableActions
}

internal fun homeClubCardPresentation(club: Club, hasBook: Boolean): HomeClubCardPresentation {
    if (club.state == "closed") {
        return HomeClubCardPresentation(
            content = HomeClubCardContent.Closed,
            canReopen = canReopenClub(club),
        )
    }
    return HomeClubCardPresentation(
        content = if (hasBook) HomeClubCardContent.Reading else HomeClubCardContent.NoBook,
        canReopen = false,
    )
}
