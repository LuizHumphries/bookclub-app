package com.bookclub.app.core.product.catalog

import kotlinx.serialization.Serializable

@Serializable
data class PagedResponse<T>(
    val items: List<T> = emptyList(),
    val page: Int = 1,
    val limit: Int = 0,
    val hasNextPage: Boolean = false,
    /** Present only on endpoints that count their rows (community notes). */
    val total: Long? = null,
)
