package com.bookclub.app.core.product.clubs

import com.bookclub.app.core.product.catalog.CatalogBook
import kotlinx.serialization.Serializable

/** A list-only projection. It is intentionally not a [ClubSnapshot]: collection details
 * are loaded authoritatively when the reader enters a Club. */
data class ClubSummary(
    val club: Club,
    val memberCount: Int,
    val bookCount: Int,
    val bookConnections: List<ClubBookConnection> = emptyList(),
    val viewerReading: ClubViewerReadingSummary? = null,
)

@Serializable
data class ClubBookConnection(
    val bookId: String,
    val externalId: String? = null,
    val hasViewerReading: Boolean = false,
)

@Serializable
data class ClubViewerReadingSummary(
    val clubBookId: String,
    val book: CatalogBook,
    val trackedPages: Int = 0,
    val readerCount: Int = 0,
)
