package com.bookclub.app.core.product.clubs

import com.bookclub.app.core.product.catalog.CatalogBook
import kotlinx.serialization.Serializable

@Serializable
data class ClubBook(
    val id: String,
    val clubId: String,
    val state: String = "unknown",
    val registeredAt: String? = null,
    val archivedAt: String? = null,
    val pastReadAt: String? = null,
    val readOn: String? = null,
    val readOnPrecision: String = "day",
    val pastReadMembers: List<PastReadMember> = emptyList(),
    val shelfGraceEndsAt: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val book: CatalogBook,
)

/** A concrete, currently writable ClubBook target for an annotation audience. */
data class ClubBookAudienceOption(
    val clubId: String,
    val clubName: String,
    val clubBookId: String,
    val bookId: String,
)

@Serializable
data class ClubBookPolicy(
    val maxAvailableClubBooks: Int? = null,
    val availableClubBooks: Int? = null,
) {
    /** A partial policy keeps the server-enforced fallback for older responses. */
    val isAtCapacity: Boolean
        get() = maxAvailableClubBooks != null &&
            availableClubBooks != null &&
            availableClubBooks >= maxAvailableClubBooks
}

@Serializable
data class ClubBooksResponse(
    val clubBooks: List<ClubBook> = emptyList(),
    val policy: ClubBookPolicy? = null,
    val page: Int = 1,
    val limit: Int = 0,
    val hasNextPage: Boolean = false,
)
