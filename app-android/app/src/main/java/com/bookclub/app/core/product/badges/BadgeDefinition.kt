package com.bookclub.app.core.product.badges

import kotlinx.serialization.Serializable

@Serializable
data class BadgeDefinition(
    val id: String,
    val family: BadgeFamily,
    val title: String,
    val description: String,
    val threshold: Long?,
    val earnedAt: String?,
    /** Required nullable key in the GET /v1/badges projection. */
    val seenAt: String?,
)
