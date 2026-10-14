package com.bookclub.app.core.product.reactions

import kotlinx.serialization.Serializable

@Serializable
data class APIClubBookPageReaction(
    val reactionId: String,
    val author: APIPageReactionAuthor,
    val bookPage: Int,
    val bookPageEnd: Int? = null,
    val content: PageReactionContent? = null,
    val createdAt: String,
    val updatedAt: String,
    val visibility: PageReactionVisibility,
    val contentRestricted: Boolean = false,
    val profileRestricted: Boolean = false,
)
