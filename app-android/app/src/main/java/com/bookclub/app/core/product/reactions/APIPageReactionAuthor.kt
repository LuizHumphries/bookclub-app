package com.bookclub.app.core.product.reactions

import kotlinx.serialization.Serializable

@Serializable
data class APIPageReactionAuthor(
    val membershipId: String,
    val profile: APIPageReactionProfile? = null,
)
