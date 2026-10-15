package com.bookclub.app.core.product.badges

import kotlinx.serialization.Serializable

@Serializable
data class BadgeFamilyProgress(
    val family: BadgeFamily,
    val current: Long?,
    val nextThreshold: Long?,
    val nextBadgeId: String?,
)
