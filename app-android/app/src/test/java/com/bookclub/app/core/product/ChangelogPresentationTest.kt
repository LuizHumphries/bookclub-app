package com.bookclub.app.core.product

import com.bookclub.app.core.product.changelog.ChangelogPresentation
import com.bookclub.app.core.product.changelog.ChangelogPresentationState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChangelogPresentationTest {
    @Test
    fun presentationDoesNotClaimOrDismissTheServerMarker() {
        var state = ChangelogPresentationState().observe("account-1", 0)
        assertTrue(state.isPresented)

        state = state.retry()
        assertTrue(state.isPresented)

        state = state.acknowledged()
        assertFalse(state.isPresented)
    }

    @Test
    fun anAccountAlreadyMarkedForThisSequenceIsNeverPresentedAgain() {
        val state = ChangelogPresentationState()
            .observe("account-1", ChangelogPresentation.CurrentSequence)

        assertFalse(state.isPresented)
    }

    @Test
    fun failedAcknowledgementCanBeRetriedAfterRefreshForTheSameAccount() {
        var state = ChangelogPresentationState().observe("account-1", 0)
        state = state.acknowledged().retry()

        state = state.observe("account-1", 0)
        assertTrue(state.isPresented)
    }

    @Test
    fun accountSwitchResetsTheSessionClaim() {
        var state = ChangelogPresentationState().observe("account-1", 0)
        state = state.acknowledged()
        state = state.observe("account-2", 0)

        assertEquals("account-2", state.accountId)
        assertTrue(state.isPresented)
    }
}
