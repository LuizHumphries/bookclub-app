package com.bookclub.app.feature.reactions.models

import com.bookclub.app.core.product.reactions.PageReactionContent
import com.bookclub.app.core.product.reactions.PageReactionVisibility
import kotlinx.serialization.Serializable

/** Shared owner/Club response model for the Reactions API. */
@Serializable
data class APIPageReaction(
    val reactionId: String,
    val ownerUserBookId: String? = null,
    val bookPage: Long,
    val bookPageEnd: Long? = null,
    val content: PageReactionContent? = null,
    val visibility: PageReactionVisibility,
    val clubBookIds: List<String> = emptyList(),
    val author: APIPageReactionAuthor? = null,
    val createdAt: String,
    val updatedAt: String,
    val contentRestricted: Boolean = false,
    val profileRestricted: Boolean = false,
)

@Serializable
data class APIPageReactionAuthor(
    val membershipId: String,
    val profile: APIPageReactionProfile? = null,
)

@Serializable
data class APIPageReactionProfile(
    val userId: String,
    val displayName: String,
    val avatarPreset: String? = null,
)
