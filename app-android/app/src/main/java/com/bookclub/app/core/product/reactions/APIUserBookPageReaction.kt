package com.bookclub.app.core.product.reactions

import kotlinx.serialization.Serializable

@Serializable
data class APIUserBookPageReaction(
    val reactionId: String,
    val ownerUserBookId: String? = null,
    val bookPage: Int,
    val bookPageEnd: Int? = null,
    val content: PageReactionContent? = null,
    val visibility: PageReactionVisibility,
    val clubBookIds: List<String> = emptyList(),
    val createdAt: String,
    val updatedAt: String,
    val author: APIPageReactionAuthor? = null,
    val contentRestricted: Boolean = false,
    val profileRestricted: Boolean = false,
)
