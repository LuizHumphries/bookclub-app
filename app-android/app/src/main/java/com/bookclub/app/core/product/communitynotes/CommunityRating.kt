package com.bookclub.app.core.product.communitynotes

import kotlinx.serialization.Serializable

/** Mean of Bookclub readers' ratings (0 to 5) and how many gave one; `count` is at least 1. */
@Serializable
data class CommunityRating(val average: Double, val count: Int) {
    init {
        require(average in 0.0..5.0 && count >= 1) { "Community rating out of range" }
    }
}
