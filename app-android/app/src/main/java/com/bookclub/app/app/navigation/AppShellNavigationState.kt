package com.bookclub.app.app.navigation

import androidx.compose.runtime.*
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.AppTab
import com.bookclub.app.feature.clubs.models.ClubSummary
import com.bookclub.app.feature.home.HomeRoute
import com.bookclub.app.feature.library.models.LibraryFilter

/** The authenticated tab/path owner; Compose state is the native Observation adapter. */
internal class AppShellNavigationState {
    var selectedTab by mutableStateOf(AppTab.Home)
    var path: List<AppRoute> by mutableStateOf(emptyList())
    val libraryFilter = mutableStateOf(LibraryFilter.Reading)
    var isLibraryFilterRequested by mutableStateOf(false)
        private set
    var departedClubIDs: Set<String> by mutableStateOf(emptySet())
        private set

    fun selectTab(tab: AppTab) { selectedTab = tab; path = emptyList() }

    fun navigate(route: HomeRoute) {
        when (route) {
            HomeRoute.Search -> selectTab(AppTab.Search)
            is HomeRoute.Library -> {
                selectTab(AppTab.Library)
                libraryFilter.value = route.filter
                isLibraryFilterRequested = true
            }
            HomeRoute.CreateClub -> { selectedTab = AppTab.Clubs; path = listOf(AppRoute.CreateClub) }
            is HomeRoute.Club -> {
                if (route.clubID in departedClubIDs) return
                selectedTab = AppTab.Clubs
                path = listOf(AppRoute.Club(route.clubID))
            }
        }
    }

    fun markClubDeparted(id: String) {
        departedClubIDs += id
        path = path.filterNot { it.clubID() == id }
    }

    fun allowClubInvitation(id: String) { departedClubIDs -= id }

    fun reconcilePublishedClubs(clubs: List<ClubSummary>) { departedClubIDs -= clubs.map { it.id }.toSet() }

    fun open(bookID: String) {
        val route = AppRoute.PersonalBook(bookID)
        if (path.lastOrNull() != route) path = listOf(route)
    }

    private fun AppRoute.clubID(): String? = when (this) {
        is AppRoute.Club -> clubId
        is AppRoute.ClubBook -> clubId
        is AppRoute.ClubInvitations -> clubId
        is AppRoute.ClubMembers -> clubId
        is AppRoute.SharedReading -> clubId
        is AppRoute.Reactions -> route.clubId
        else -> null
    }
}
