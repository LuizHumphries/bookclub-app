package com.bookclub.app.ui

import com.bookclub.app.core.product.Club
import com.bookclub.app.core.product.ClubMembership
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeClubCardPresentationTest {
    @Test
    fun closedStateAlwaysReplacesBookOrEmptyPresentationWithTheLock() {
        val owner = club(state = "closed", role = "owner", actions = listOf("reopen_club"))
        val member = club(state = "closed", role = "member", actions = listOf("reopen_club"))

        assertEquals(HomeClubCardContent.Closed, homeClubCardPresentation(owner, hasBook = true).content)
        assertEquals(HomeClubCardContent.Closed, homeClubCardPresentation(member, hasBook = false).content)
        assertTrue(homeClubCardPresentation(owner, hasBook = true).canReopen)
        assertFalse(homeClubCardPresentation(member, hasBook = false).canReopen)
    }

    @Test
    fun reopenRequiresAnActiveOwnerAndTheExactServerAction() {
        val ownerWithoutAction = club(state = "closed", role = "owner")
        val blockedOwner = club(
            state = "closed",
            role = "owner",
            membershipState = "blocked",
            actions = listOf("reopen_club"),
        )

        assertFalse(homeClubCardPresentation(ownerWithoutAction, hasBook = false).canReopen)
        assertFalse(homeClubCardPresentation(blockedOwner, hasBook = false).canReopen)
    }

    @Test
    fun openStateDistinguishesARealBookFromTheTextOnlyEmptyState() {
        val open = club(state = "open", role = "member")

        assertEquals(HomeClubCardContent.Reading, homeClubCardPresentation(open, hasBook = true).content)
        assertEquals(HomeClubCardContent.NoBook, homeClubCardPresentation(open, hasBook = false).content)
    }

    private fun club(
        state: String,
        role: String,
        membershipState: String = "active",
        actions: List<String> = emptyList(),
    ) = Club(
        id = "club-1",
        name = "After Hours",
        state = state,
        viewerMembership = ClubMembership(
            id = "membership-1",
            role = role,
            state = membershipState,
        ),
        availableActions = actions,
    )
}
