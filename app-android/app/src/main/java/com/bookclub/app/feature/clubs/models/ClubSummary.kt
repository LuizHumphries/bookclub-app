package com.bookclub.app.feature.clubs.models

import com.bookclub.app.feature.clubs.services.contract.ClubAction

class ClubSummary(
    val id: String,
    val name: String,
    val memberCount: Int,
    val isOwner: Boolean,
    val reading: ClubReading?,
    val description: String? = null,
    val bookCount: Int = 0,
    val bookConnections: List<ClubBookConnection> = emptyList(),
    val state: ClubState = ClubState.Open,
    canReopen: Boolean = false,
    val isRestricted: Boolean = false,
    avatarPreset: String? = null,
) {
    val canReopen: Boolean = state == ClubState.Closed && isOwner && canReopen
    val avatarPreset: String? = avatarPreset.takeUnless { isRestricted }

    constructor(apiClub: APIClub, memberCount: Int = 0, reading: ClubReading? = null,
                bookCount: Int = 0, bookConnections: List<ClubBookConnection> = emptyList()) : this(
        id = apiClub.id, name = apiClub.name, memberCount = memberCount,
        isOwner = apiClub.viewerMembership?.role == "owner", reading = reading,
        description = apiClub.description, bookCount = bookCount, bookConnections = bookConnections,
        state = apiClub.state,
        canReopen = apiClub.viewerMembership?.state == "active" && ClubAction.Reopen in apiClub.availableActions,
        isRestricted = apiClub.isRestricted, avatarPreset = apiClub.avatarPreset,
    )

    fun withMemberCount(count: Int): ClubSummary = ClubSummary(
        id, name, count, isOwner, reading, description, bookCount, bookConnections,
        state, canReopen, isRestricted, avatarPreset,
    )
    override fun equals(other: Any?): Boolean = other is ClubSummary && other.id == id && other.name == name && other.memberCount == memberCount && other.isOwner == isOwner && other.reading == reading && other.description == description && other.bookCount == bookCount && other.bookConnections == bookConnections && other.state == state && other.canReopen == canReopen && other.isRestricted == isRestricted && other.avatarPreset == avatarPreset
    override fun hashCode(): Int = listOf(id, name, memberCount, isOwner, reading, description, bookCount, bookConnections, state, canReopen, isRestricted, avatarPreset).hashCode()

    val avatarID: String get() = if (isRestricted) "" else id

    /** Localized read-only identity; never use this value in mutation payloads. */
    fun visibleName(restrictedFallback: String): String = if (isRestricted) restrictedFallback else name
}
