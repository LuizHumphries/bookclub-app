package com.bookclub.app.feature.clubs.services.contract

import com.bookclub.app.feature.userbook.models.APIBook

@kotlinx.serialization.Serializable
data class APIPastReadMember(val membershipId: String, val outcome: String)
@kotlinx.serialization.Serializable
data class APIPastReadReview(val clubBookId: String, val membershipId: String, val outcome: String,
    val pendingReview: Boolean, val readingRecordId: String?, val readOn: String?, val pastReadAt: String, val book: APIBook) {
    val id: String get() = "$clubBookId:$membershipId"
    val isRead: Boolean get() = outcome == "read"
}

@kotlinx.serialization.Serializable
data class APIPastReadReviewsPage(val reviews: List<APIPastReadReview>, val page: Int, val limit: Int, val hasNextPage: Boolean)
