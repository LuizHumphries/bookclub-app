package com.bookclub.app.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import org.junit.Assert.*
import org.junit.Test

class NativeRouteStateRegistryTests {
    @Test fun pushingAChildRetainsItsParentUntilThatEntryIsPopped() {
        val registry = NativeRouteStateRegistry()
        val parent = AppRoute.PersonalBook("book")
        val child = AppRoute.ClubBook("club", "book")
        val parentOwner = registry.owner(AppTab.Library, parent)
        val parentState = model(parentOwner)
        registry.retain(AppTab.Library, listOf(parent, child))
        assertSame(parentOwner, registry.owner(AppTab.Library, parent))
        assertFalse(parentState.cleared)
        val childState = model(registry.owner(AppTab.Library, child))
        registry.retain(AppTab.Library, listOf(parent))
        assertTrue(childState.cleared)
        assertFalse(parentState.cleared)
        registry.retain(AppTab.Library, emptyList())
        assertTrue(parentState.cleared)
    }

    @Test fun equalRoutesHaveIndependentStateAndSessionResetClearsEveryEntry() {
        val registry = NativeRouteStateRegistry()
        val first = AppRoute.Club("club")
        val second = AppRoute.Club("club")
        assertEquals(first, second)
        val firstOwner = registry.owner(AppTab.Clubs, first)
        val secondOwner = registry.owner(AppTab.Clubs, second)
        assertNotSame(firstOwner, secondOwner)
        val firstState = model(firstOwner); val secondState = model(secondOwner)
        val rootState = model(registry.owner(AppTab.Clubs, null))
        registry.retain(AppTab.Clubs, listOf(first, second))
        registry.clear()
        assertTrue(firstState.cleared); assertTrue(secondState.cleared); assertTrue(rootState.cleared)
        assertNotSame(firstOwner, registry.owner(AppTab.Clubs, first))
    }

    private fun model(owner: ViewModelStoreOwner): State = ViewModelProvider(owner, object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = State() as T
    })[State::class.java]

    private class State : ViewModel() {
        var cleared = false
        override fun onCleared() { cleared = true }
    }
}
