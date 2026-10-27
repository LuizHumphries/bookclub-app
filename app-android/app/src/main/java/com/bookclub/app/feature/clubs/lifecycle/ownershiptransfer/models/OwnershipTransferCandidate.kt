package com.bookclub.app.feature.clubs.lifecycle.ownershiptransfer.models

import com.bookclub.app.feature.clubs.models.APIClubMembership

data class OwnershipTransferCandidate(val membership: APIClubMembership) {
    val id get() = membership.id
    val membershipID get() = membership.id
    val user get() = membership.user
    val role get() = membership.role
    val state get() = membership.state
    val availableActions get() = membership.availableActions.orEmpty()
}
