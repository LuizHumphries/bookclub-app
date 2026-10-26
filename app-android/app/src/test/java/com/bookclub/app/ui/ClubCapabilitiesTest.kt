package com.bookclub.app.ui

import com.bookclub.app.feature.clubs.models.APIClub
import com.bookclub.app.feature.clubs.models.ClubState
import com.bookclub.app.feature.clubs.services.contract.MembershipAction
import com.bookclub.app.feature.clubs.models.ClubBookPolicy
import com.bookclub.app.feature.clubs.models.APIClubMembership
import com.bookclub.app.feature.clubs.detail.models.ClubSnapshot
import com.bookclub.app.feature.clubs.detail.models.ClubDetailSurfaceCapabilities
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClubCapabilitiesTest {
    @Test
    fun sharedReadingDetailsBelongToMembersWhileManagementBelongsToManagers() {
        val member = APIClubMembership(
            id = "membership-1",
            role = "member",
            state = "active",
            joinedAt = null, blockedAt = null, createdAt = "now", updatedAt = "now", user = null, availableActions = null,
        )
        val memberCapabilities = capabilities(
            snapshot(
                ClubBookPolicy(),
                viewer = member,
                memberships = listOf(member),
            )
        )
        assertTrue(memberCapabilities.canViewSharedReadingDetails)
        assertFalse(memberCapabilities.canDeleteClubBook)

        val ownerCapabilities = capabilities(snapshot(ClubBookPolicy()))
        assertTrue(ownerCapabilities.canDeleteClubBook)
        assertFalse(ownerCapabilities.canViewSharedReadingDetails)
    }

    @Test
    fun fullCapacityHidesAddButKeepsBookManagement() {
        val capabilities = capabilities(
            snapshot(ClubBookPolicy(maxAvailableClubBooks = 4, availableClubBooks = 4))
        )

        assertFalse(capabilities.canAddClubBook)
        assertTrue(capabilities.canDeleteClubBook)
    }

    @Test
    fun availableOrPartialCapacityKeepsAddVisible() {
        assertTrue(
            capabilities(
                snapshot(ClubBookPolicy(maxAvailableClubBooks = 4, availableClubBooks = 3))
            ).canAddClubBook
        )
        assertTrue(
            capabilities(
                snapshot(ClubBookPolicy(maxAvailableClubBooks = null, availableClubBooks = 4))
            ).canAddClubBook
        )
    }

    @Test
    fun leaveUsesTheMatchingRosterActionWhenViewerProjectionOmitsActions() {
        val viewerProjection = APIClubMembership(
            id = "membership-1",
            role = "admin",
            state = "active",
            joinedAt = null, blockedAt = null, createdAt = "now", updatedAt = "now", user = null, availableActions = null,
        )
        val roster = viewerProjection.copy(availableActions = listOf(MembershipAction.LeaveClub))

        assertTrue(
            capabilities(
                snapshot(
                    ClubBookPolicy(maxAvailableClubBooks = 4, availableClubBooks = 3),
                    viewer = viewerProjection,
                    memberships = listOf(roster),
                )
            ).canLeaveClub
        )
    }

    @Test
    fun leaveFailsClosedForMismatchedUnrelatedMissingOrActionlessRosterRows() {
        val viewer = APIClubMembership(
            id = "membership-1",
            role = "admin",
            state = "active",
            joinedAt = null, blockedAt = null, createdAt = "now", updatedAt = "now", user = null, availableActions = null,
        )
        val leaveRow = viewer.copy(availableActions = listOf(MembershipAction.LeaveClub))

        assertFalse(
            capabilities(
                snapshot(
                    ClubBookPolicy(),
                    viewer = viewer,
                    memberships = listOf(leaveRow.copy(role = "member")),
                )
            ).canLeaveClub
        )
        assertFalse(
            capabilities(
                snapshot(
                    ClubBookPolicy(),
                    viewer = viewer,
                    memberships = listOf(leaveRow.copy(state = "blocked")),
                )
            ).canLeaveClub
        )
        assertFalse(
            capabilities(
                snapshot(
                    ClubBookPolicy(),
                    viewer = viewer,
                    memberships = listOf(viewer),
                )
            ).canLeaveClub
        )
        assertFalse(
            capabilities(
                snapshot(
                    ClubBookPolicy(),
                    viewer = viewer,
                    memberships = listOf(
                        leaveRow.copy(id = "membership-unrelated"),
                    ),
                )
            ).canLeaveClub
        )
        assertFalse(
            capabilities(
                snapshot(
                    ClubBookPolicy(),
                    viewer = viewer,
                    memberships = emptyList(),
                )
            ).canLeaveClub
        )
    }

    private fun capabilities(snapshot: ClubSnapshot): ClubDetailSurfaceCapabilities = ClubDetailSurfaceCapabilities.resolve(snapshot.club, snapshot.memberships, snapshot.clubBookPolicy)

    private fun snapshot(
        policy: ClubBookPolicy,
        viewer: APIClubMembership = APIClubMembership(
            id = "membership-1",
            role = "owner",
            state = "active",
            joinedAt = null, blockedAt = null, createdAt = "now", updatedAt = "now", user = null, availableActions = null,
        ),
        memberships: List<APIClubMembership> = listOf(viewer),
    ): ClubSnapshot {
        return ClubSnapshot(
            club = APIClub(
                id = "club-1",
                name = "After Hours",
                state = ClubState.Open,
                description = null, avatarPreset = null,
                viewerMembership = viewer,
            ),
            memberships = memberships,
            membershipPolicy = null,
            books = emptyList(),
            clubBookPolicy = policy,
            readings = emptyList(),
        )
    }
}
