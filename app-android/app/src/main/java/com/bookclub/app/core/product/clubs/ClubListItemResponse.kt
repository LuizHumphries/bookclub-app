package com.bookclub.app.core.product.clubs

import kotlinx.serialization.Serializable

/** Wire shape for listClubs. Club identity remains separate from the aggregate payload. */
@Serializable
data class ClubListItemResponse(
    val id: String,
    val name: String,
    val description: String? = null,
    val avatarPreset: String? = null,
    val state: String = "unknown",
    val allowsReadingImport: Boolean = true,
    val readingMode: String = "free_choice",
    val sharedReadingDurationDays: Int = 30,
    val lateJoinPolicy: String = "wait_for_next",
    val closedAt: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val viewerMembership: ClubMembership? = null,
    val availableActions: List<String> = emptyList(),
    val isRestricted: Boolean = false,
    val summary: ClubListSummaryResponse,
) {
    fun toSummary(): ClubSummary = ClubSummary(
        club = Club(
            id = id,
            name = name,
            description = description,
            avatarPreset = avatarPreset,
            state = state,
            allowsReadingImport = allowsReadingImport,
            readingMode = readingMode,
            sharedReadingDurationDays = sharedReadingDurationDays,
            lateJoinPolicy = lateJoinPolicy,
            closedAt = closedAt,
            createdAt = createdAt,
            updatedAt = updatedAt,
            viewerMembership = viewerMembership,
            availableActions = availableActions,
            isRestricted = isRestricted,
        ),
        memberCount = summary.memberCount.coerceAtLeast(0),
        bookCount = summary.bookCount.coerceAtLeast(0),
        bookConnections = summary.bookConnections,
        viewerReading = summary.viewerReading,
    )
}

@Serializable
data class ClubListSummaryResponse(
    val memberCount: Int = 0,
    val bookCount: Int = 0,
    val bookConnections: List<ClubBookConnection> = emptyList(),
    val viewerReading: ClubViewerReadingSummary? = null,
)
