package com.bookclub.app.feature.clubs.services.contract

import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.core.product.ProductPaginationException
import com.bookclub.app.core.product.mutationBody
import com.bookclub.app.feature.clubs.models.*
import kotlinx.serialization.Serializable

suspend fun ClubContractService.createPastReadClubBook(clubID: String, source: String, externalID: String, memberCompletion: String = "all_read",
    notReadMembershipIds: List<String> = emptyList(), readOn: PartialDate? = null, rereadMembershipIds: List<String> = emptyList(), clientMutationId: String): APIClubBook {
    require(memberCompletion in setOf("all_read", "some_not_read") && (memberCompletion == "all_read" || notReadMembershipIds.isNotEmpty()))
    val request = PastReadClubBookRequest(source, externalID, readOn, PastReadMemberCompletionRequest(memberCompletion, if (memberCompletion == "some_not_read") notReadMembershipIds.distinct() else emptyList()), rereadMembershipIds.distinct(), clientMutationId)
    return decode(OperationId.CREATE_PAST_READ_CLUB_BOOK, mapOf("clubId" to clubID), jsonBody = client.json.encodeToString(PastReadClubBookRequest.serializer(), request))
}
suspend fun ClubContractService.listPastReadReviews(clubID: String, pageLimit: Int = 1_000): List<APIPastReadReview> {
    require(pageLimit > 0); val maximum = minOf(pageLimit, 1_000); var page = 1; val reviews = mutableListOf<APIPastReadReview>()
    while (page <= maximum) {
        val value = decode<APIPastReadReviewsPage>(OperationId.LIST_PAST_READ_REVIEWS, mapOf("clubId" to clubID), listOf("page" to page.toString(), "limit" to "100"))
        if (value.page != page) throw ProductPaginationException("Unexpected review page")
        reviews += value.reviews; if (!value.hasNextPage) break
        if (value.reviews.isEmpty() || page == maximum) throw ProductPaginationException("Review pagination did not converge")
        page++
    }
    return reviews
}
suspend fun ClubContractService.resolvePastReadReview(clubID: String, clubBookID: String, outcome: String, clientMutationId: String): APIPastReadReview {
    require(outcome == "read" || outcome == "not_read")
    return decode(OperationId.RESOLVE_PAST_READ_REVIEW, mapOf("clubId" to clubID, "clubBookId" to clubBookID), jsonBody = client.json.encodeToString(ResolvePastReadReviewRequest.serializer(), ResolvePastReadReviewRequest(outcome, clientMutationId)))
}
suspend fun ClubContractService.finishClubBook(clubID: String, clubBookID: String, clientMutationId: String): APIClubBook = decode(OperationId.FINISH_CLUB_BOOK, mapOf("clubId" to clubID, "clubBookId" to clubBookID), jsonBody = mutationBody(clientMutationId))
suspend fun ClubContractService.extendClubBookGrace(clubID: String, clubBookID: String, clientMutationId: String): APIClubBook = decode(OperationId.EXTEND_CLUB_BOOK_GRACE, mapOf("clubId" to clubID, "clubBookId" to clubBookID), jsonBody = mutationBody(clientMutationId))
suspend fun ClubContractService.withdrawClubReading(clubID: String, readingID: String, clientMutationId: String): APIClubReading = decode(OperationId.WITHDRAW_CLUB_READING, mapOf("clubId" to clubID, "readingId" to readingID), jsonBody = mutationBody(clientMutationId))
