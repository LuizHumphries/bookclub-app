package com.bookclub.app.core.product.clubs

import kotlinx.serialization.Serializable

@Serializable
data class Club(
    val id: String,
    val name: String,
    val description: String? = null,
    val image: String? = null,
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
) {
    val isOpen: Boolean get() = state == "open"
    val visibleName: String? get() = name.takeUnless { isRestricted }
    val visibleDescription: String? get() = description.takeUnless { isRestricted }
    val visibleImage: String? get() = image.takeUnless { isRestricted }
    val canManage: Boolean
        get() = viewerMembership?.state == "active" && viewerMembership.role in setOf("owner", "admin")
}

@Serializable
data class ClubImageResponse(val image: String)
