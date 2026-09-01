package com.bookclub.app.ui

import com.bookclub.app.core.product.Club
import com.bookclub.app.core.product.ClubBookPolicy
import com.bookclub.app.core.product.ClubMembership
import com.bookclub.app.core.product.ClubSnapshot
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClubCapabilitiesTest {
    @Test
    fun fullCapacityHidesAddButKeepsBookManagement() {
        val capabilities = clubCapabilities(
            snapshot(ClubBookPolicy(maxAvailableClubBooks = 4, availableClubBooks = 4))
        )

        assertFalse(capabilities.canAddBook)
        assertTrue(capabilities.canManageBooks)
    }

    @Test
    fun availableOrPartialCapacityKeepsAddVisible() {
        assertTrue(
            clubCapabilities(
                snapshot(ClubBookPolicy(maxAvailableClubBooks = 4, availableClubBooks = 3))
            ).canAddBook
        )
        assertTrue(
            clubCapabilities(
                snapshot(ClubBookPolicy(maxAvailableClubBooks = null, availableClubBooks = 4))
            ).canAddBook
        )
    }

    private fun snapshot(policy: ClubBookPolicy): ClubSnapshot {
        val viewer = ClubMembership(
            id = "membership-1",
            role = "owner",
            state = "active",
        )
        return ClubSnapshot(
            club = Club(
                id = "club-1",
                name = "After Hours",
                state = "open",
                viewerMembership = viewer,
            ),
            memberships = listOf(viewer),
            membershipPolicy = null,
            books = emptyList(),
            bookPolicy = policy,
            readings = emptyList(),
        )
    }
}
