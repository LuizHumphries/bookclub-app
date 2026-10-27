package com.bookclub.app.core.product.clubs

import com.bookclub.app.feature.clubs.models.ClubBookPolicy

import com.bookclub.app.feature.userbook.models.APIBook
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
    val book: APIBook,
)

/** A concrete, currently writable ClubBook target for an annotation audience. */
data class ClubBookAudienceOption(
    val clubId: String,
    val clubName: String,
    val clubBookId: String,
    val bookId: String,
)



@Serializable
data class ClubBooksResponse(
    val clubBooks: List<ClubBook> = emptyList(),
    val policy: ClubBookPolicy? = null,
    val page: Int = 1,
    val limit: Int = 0,
    val hasNextPage: Boolean = false,
)
