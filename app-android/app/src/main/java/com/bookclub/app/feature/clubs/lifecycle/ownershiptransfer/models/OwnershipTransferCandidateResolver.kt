package com.bookclub.app.feature.clubs.lifecycle.ownershiptransfer.models

import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.services.contract.MembershipAction

object OwnershipTransferCandidateResolver {
    fun resolve(club: APIClub, memberships: List<APIClubMembership>): List<OwnershipTransferCandidate> {
        val viewer = club.viewerMembership ?: return emptyList()
        if (viewer.role != "owner" || viewer.state != "active") return emptyList()
        return memberships.filter { it.id != viewer.id && MembershipAction.TransferOwnership in it.availableActions.orEmpty() }.map(::OwnershipTransferCandidate)
    }
    fun candidates(club: APIClub, memberships: List<APIClubMembership>) = resolve(club, memberships)
}
