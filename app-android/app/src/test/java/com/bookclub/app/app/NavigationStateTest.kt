package com.bookclub.app.app

import com.bookclub.app.core.product.clubs.Club
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationStateTest {
    @Test
    fun selectingTheActiveTabReturnsItToItsRoot() {
        val state = BookclubUiState(
            selectedTab = AppTab.Clubs,
            detailRoute = AppRoute.SharedReading("club-id"),
            detailBackStack = listOf(AppRoute.Club("club-id")),
        )

        val result = state.selectingTab(AppTab.Clubs)

        assertEquals(AppTab.Clubs, result.selectedTab)
        assertNull(result.detailRoute)
        assertTrue(result.detailBackStack.isEmpty())
    }

    @Test
    fun selectingAnotherTabMovesTheIndicatorAndClearsThePath() {
        val state = BookclubUiState(
            selectedTab = AppTab.Search,
            detailRoute = AppRoute.SearchBookDetail("book-id"),
        )

        val result = state.selectingTab(AppTab.Library)

        assertEquals(AppTab.Library, result.selectedTab)
        assertNull(result.detailRoute)
        assertTrue(result.detailBackStack.isEmpty())
    }
}
