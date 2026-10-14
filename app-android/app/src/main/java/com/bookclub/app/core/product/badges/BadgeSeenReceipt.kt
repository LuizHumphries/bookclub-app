package com.bookclub.app.core.product.badges

import kotlinx.serialization.Serializable

@Serializable
data class BadgeSeenReceipt(
    val id: String,
    val seenAt: String,
)
