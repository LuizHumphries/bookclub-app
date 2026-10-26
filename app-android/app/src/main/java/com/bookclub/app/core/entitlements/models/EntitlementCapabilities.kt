package com.bookclub.app.core.entitlements.models

import kotlinx.serialization.Serializable

/** Effective server decisions only; clients never infer an entitlement from a tier. */
@Serializable
data class EntitlementCapabilities(
    val perks: EntitlementPerks,
    val account: Account,
    val clubs: List<EntitledClubCapacity>,
) {
    @Serializable
    data class Account(val limits: AccountCapacityLimits)
}

@Serializable
data class EntitlementPerks(
    val advancedStats: Boolean,
    val retrospectiva: Boolean,
    val libraryImport: Boolean,
)

@Serializable
data class AccountCapacityLimits(
    val maxOpenOwnedClubs: Int,
    val maxTotalMemberships: Int,
)

@Serializable
data class ClubCapacityLimits(
    val maxMembershipsPerClub: Int,
    val maxAvailableClubBooks: Int,
)

@Serializable
data class EntitledClubCapacity(
    val clubId: String,
    val limits: ClubCapacityLimits,
)

enum class EntitlementPerk { AdvancedStats, Retrospectiva, LibraryImport }
