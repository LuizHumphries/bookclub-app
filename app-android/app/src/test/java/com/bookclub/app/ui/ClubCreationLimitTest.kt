package com.bookclub.app.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClubCreationLimitTest {
    @Test
    fun clubsTabCreateAndEnterActionsUseFreeLimitAtTwoLoadedClubs() {
        assertFalse(isClubCreationBlockedByFreeLimit(0))
        assertFalse(isClubCreationBlockedByFreeLimit(1))
        assertTrue(isClubCreationBlockedByFreeLimit(2))
        assertTrue(isClubCreationBlockedByFreeLimit(3))
    }
}
