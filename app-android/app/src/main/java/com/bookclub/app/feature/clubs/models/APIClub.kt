package com.bookclub.app.feature.clubs.models

import com.bookclub.app.feature.clubs.services.contract.ClubAction

/** Normalized product projection; endpoint DTOs remain strict transport adapters. */
data class APIClub(
    val id: String,
    val name: String,
    val description: String?,
    val avatarPreset: String?,
    val state: ClubState,
    val allowsReadingImport: Boolean? = null,
    val readingMode: String? = null,
    val sharedReadingDurationDays: Int? = null,
    val lateJoinPolicy: String? = null,
    val closedAt: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val viewerMembership: APIClubMembership? = null,
    val availableActions: List<ClubAction> = emptyList(),
    val isRestricted: Boolean = false,
) {
    val avatarID: String get() = if (isRestricted) "" else id

    /** Localized read-only identity; never use this value in mutation payloads. */
    fun visibleName(restrictedFallback: String): String = if (isRestricted) restrictedFallback else name
}
