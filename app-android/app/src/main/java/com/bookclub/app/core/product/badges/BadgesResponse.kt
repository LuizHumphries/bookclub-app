package com.bookclub.app.core.product.badges

import kotlinx.serialization.Serializable

@Serializable
data class BadgesResponse(
    val items: List<BadgeDefinition>,
    val families: List<BadgeFamilyProgress>,
)
