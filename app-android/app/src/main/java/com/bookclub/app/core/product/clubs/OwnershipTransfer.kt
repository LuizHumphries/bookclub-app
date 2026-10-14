package com.bookclub.app.core.product.clubs

import kotlinx.serialization.Serializable

@Serializable
data class OwnershipTransferPolicy(
    val maxOpenOwnedClubs: Int = 0,
    val openOwnedClubs: Int = 0,
    val openOwnedClubsAfterTransfer: Int = 0,
)

@Serializable
data class OwnershipTransferPreview(
    val candidateMembershipId: String,
    val eligible: Boolean,
    val rejectionReason: String? = null,
    val policy: OwnershipTransferPolicy? = null,
)

@Serializable
data class OwnershipTransferResult(
    val club: Club,
    val newOwnerMembership: ClubMembership,
    val previousOwnerMembership: ClubMembership,
)
