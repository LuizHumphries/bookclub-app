package com.bookclub.app.app

import com.bookclub.app.app.navigation.AppShellNavigationState
import com.bookclub.app.feature.home.HomeRoute
import com.bookclub.app.feature.library.models.LibraryFilter
import org.junit.Assert.*
import org.junit.Test

class NavigationStateTest {
    @Test fun selectingTheActiveTabReturnsItToItsRoot() {
        val navigation = AppShellNavigationState()
        navigation.selectedTab = AppTab.Clubs
        navigation.path = listOf(AppRoute.Club("club-id"), AppRoute.SharedReading("club-id"))
        navigation.selectTab(AppTab.Clubs)
        assertEquals(AppTab.Clubs, navigation.selectedTab)
        assertTrue(navigation.path.isEmpty())
    }

    @Test fun selectingAnotherTabMovesTheIndicatorAndClearsThePath() {
        val navigation = AppShellNavigationState()
        navigation.selectedTab = AppTab.Search
        navigation.path = listOf(AppRoute.SearchBookDetail("book-id"))
        navigation.selectTab(AppTab.Library)
        assertEquals(AppTab.Library, navigation.selectedTab)
        assertTrue(navigation.path.isEmpty())
    }

    @Test fun aDepartedClubsQueuedHomeRouteStaysBlockedUntilAFreshInvitation() {
        val navigation = AppShellNavigationState()
        navigation.navigate(HomeRoute.Club("club"))
        navigation.path += AppRoute.ClubBook("club", "book")
        navigation.markClubDeparted("club")
        assertTrue(navigation.path.isEmpty())
        navigation.navigate(HomeRoute.Club("club"))
        assertTrue(navigation.path.isEmpty())
        navigation.allowClubInvitation("club")
        navigation.navigate(HomeRoute.Club("club"))
        assertEquals(listOf(AppRoute.Club("club")), navigation.path)
    }

    @Test fun aHomeStatPreservesTheExplicitLibraryFilterAcrossAnEmptyResult() {
        val navigation = AppShellNavigationState()
        navigation.navigate(HomeRoute.Library(LibraryFilter.WantToRead))
        assertEquals(AppTab.Library, navigation.selectedTab)
        assertTrue(navigation.isLibraryFilterRequested)
        assertEquals(LibraryFilter.WantToRead, navigation.libraryFilter.value)
    }
}
