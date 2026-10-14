package com.bookclub.app.ui

import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.core.product.clubs.ClubMembership
import com.bookclub.app.feature.clubs.models.isClubCreationBlockedByFreeLimit
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClubCreationLimitTest {
    private fun club(id: String, role: String, state: String = "open", membershipState: String = "active") = Club(
        id = id,
        name = id,
        state = state,
        viewerMembership = ClubMembership(id = "m-$id", role = role, state = membershipState),
    )

    @Test
    fun creationIsBlockedByTotalMembershipsAtTwo() {
        assertFalse(isClubCreationBlockedByFreeLimit(emptyList()))
        assertFalse(isClubCreationBlockedByFreeLimit(listOf(club("a", "member"))))
        assertTrue(isClubCreationBlockedByFreeLimit(listOf(club("a", "member"), club("b", "member"))))
    }

    @Test
    fun creationIsBlockedByTwoOpenOwnedClubs() {
        assertTrue(isClubCreationBlockedByFreeLimit(listOf(club("a", "owner"), club("b", "owner"))))
    }

    @Test
    fun closedOwnedClubsDoNotConsumeTheOwnedLimitButStillConsumeMemberships() {
        val one = listOf(club("a", "owner", state = "closed"))
        assertFalse(isClubCreationBlockedByFreeLimit(one))
        assertTrue(isClubCreationBlockedByFreeLimit(one + club("b", "owner", state = "closed")))
    }

    @Test
    fun adminAndMemberRolesAreNotOwned() {
        assertTrue(com.bookclub.app.app.openOwnedClubCount(listOf(club("a", "admin"), club("b", "member"))) == 0)
    }
}
