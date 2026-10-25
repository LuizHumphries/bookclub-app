package com.bookclub.app.core.product.reactions

import kotlinx.serialization.Serializable

@Serializable
data class APIPageReactionProfile(
    val userId: String,
    val displayName: String,
    val avatarPreset: String? = null,
)
