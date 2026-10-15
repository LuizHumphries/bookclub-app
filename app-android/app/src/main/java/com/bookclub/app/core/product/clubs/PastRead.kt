package com.bookclub.app.core.product.clubs

import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.core.product.catalog.CatalogBook
import kotlinx.serialization.Serializable

@Serializable
data class PastReadMember(
    val membershipId: String,
    val outcome: String,
)

/** The explicit member completion choice required when a manager adds a Past Read. */
data class PastReadImportDraft(
    val memberCompletionSelection: String = "all_read",
    val notReadMembershipIds: List<String> = emptyList(),
    val readOn: PartialDate? = null,
    val rereadMembershipIds: List<String> = emptyList(),
) {
    init {
        require(memberCompletionSelection in setOf("all_read", "some_not_read"))
        if (memberCompletionSelection == "some_not_read") {
            require(notReadMembershipIds.isNotEmpty())
        }
    }
}

@Serializable
data class PastReadReview(
    val clubBookId: String,
    val membershipId: String,
    val outcome: String,
    val pendingReview: Boolean,
    val readingRecordId: String? = null,
    val readOn: String? = null,
    val readOnPrecision: String = "day",
    val pastReadAt: String,
    val book: CatalogBook,
) {
    val isPending: Boolean get() = pendingReview
    val isRead: Boolean get() = outcome == "read"
}

@Serializable
data class PastReadReviewsResponse(
    val page: Int = 1,
    val limit: Int = 0,
    val hasNextPage: Boolean = false,
    val reviews: List<PastReadReview> = emptyList(),
)
