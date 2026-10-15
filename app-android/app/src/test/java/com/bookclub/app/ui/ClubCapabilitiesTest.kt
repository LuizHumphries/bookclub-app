package com.bookclub.app.ui

import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.core.product.clubs.ClubBookPolicy
import com.bookclub.app.core.product.clubs.ClubMembership
import com.bookclub.app.core.product.clubs.ClubSnapshot
import com.bookclub.app.feature.clubs.detail.models.clubCapabilities
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClubCapabilitiesTest {
    @Test
    fun sharedReadingDetailsBelongToMembersWhileManagementBelongsToManagers() {
        val member = ClubMembership(
            id = "membership-1",
            role = "member",
            state = "active",
        )
        val memberCapabilities = clubCapabilities(
            snapshot(
                ClubBookPolicy(),
                viewer = member,
                memberships = listOf(member),
            )
        )
        assertTrue(memberCapabilities.canViewSharedReadingDetails)
        assertFalse(memberCapabilities.canManageBooks)

        val ownerCapabilities = clubCapabilities(snapshot(ClubBookPolicy()))
        assertTrue(ownerCapabilities.canManageBooks)
        assertFalse(ownerCapabilities.canViewSharedReadingDetails)
    }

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

    @Test
    fun leaveUsesTheMatchingRosterActionWhenViewerProjectionOmitsActions() {
        val viewerProjection = ClubMembership(
            id = "membership-1",
            role = "admin",
            state = "active",
            availableActions = null,
        )
        val roster = viewerProjection.copy(availableActions = listOf("leave_club"))

        assertTrue(
            clubCapabilities(
                snapshot(
                    ClubBookPolicy(maxAvailableClubBooks = 4, availableClubBooks = 3),
                    viewer = viewerProjection,
                    memberships = listOf(roster),
                )
            ).canLeave
        )
    }

    @Test
    fun leaveFailsClosedForMismatchedUnrelatedMissingOrActionlessRosterRows() {
        val viewer = ClubMembership(
            id = "membership-1",
            role = "admin",
            state = "active",
        )
        val leaveRow = viewer.copy(availableActions = listOf("leave_club"))

        assertFalse(
            clubCapabilities(
                snapshot(
                    ClubBookPolicy(),
                    viewer = viewer,
                    memberships = listOf(leaveRow.copy(role = "member")),
                )
            ).canLeave
        )
        assertFalse(
            clubCapabilities(
                snapshot(
                    ClubBookPolicy(),
                    viewer = viewer,
                    memberships = listOf(leaveRow.copy(state = "blocked")),
                )
            ).canLeave
        )
        assertFalse(
            clubCapabilities(
                snapshot(
                    ClubBookPolicy(),
                    viewer = viewer,
                    memberships = listOf(viewer),
                )
            ).canLeave
        )
        assertFalse(
            clubCapabilities(
                snapshot(
                    ClubBookPolicy(),
                    viewer = viewer,
                    memberships = listOf(
                        leaveRow.copy(id = "membership-unrelated"),
                    ),
                )
            ).canLeave
        )
        assertFalse(
            clubCapabilities(
                snapshot(
                    ClubBookPolicy(),
                    viewer = viewer,
                    memberships = emptyList(),
                )
            ).canLeave
        )
    }

    private fun snapshot(
        policy: ClubBookPolicy,
        viewer: ClubMembership = ClubMembership(
            id = "membership-1",
            role = "owner",
            state = "active",
        ),
        memberships: List<ClubMembership> = listOf(viewer),
    ): ClubSnapshot {
        return ClubSnapshot(
            club = Club(
                id = "club-1",
                name = "After Hours",
                state = "open",
                viewerMembership = viewer,
            ),
            memberships = memberships,
            membershipPolicy = null,
            books = emptyList(),
            bookPolicy = policy,
            readings = emptyList(),
        )
    }
}
