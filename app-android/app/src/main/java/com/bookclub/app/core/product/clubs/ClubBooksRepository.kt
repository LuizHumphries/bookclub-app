package com.bookclub.app.core.product.clubs

import com.bookclub.app.feature.badges.models.*

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.network.executeDecoded
import com.bookclub.app.core.network.executeEmpty
import com.bookclub.app.core.product.ClubBookMutation
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.core.product.ProductPaginationException
import com.bookclub.app.core.product.ProductPaging
import com.bookclub.app.core.product.ProductRepository.Companion.MAX_PAGES
import com.bookclub.app.core.product.ProductRepository.Companion.mutationId
import com.bookclub.app.core.product.badges.*
import com.bookclub.app.core.product.body
import com.bookclub.app.core.product.catalog.*
import com.bookclub.app.core.product.communitynotes.*
import com.bookclub.app.core.product.mutationBody
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.core.product.sharedreading.*
import com.bookclub.app.core.product.userbook.*
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

internal class ClubBooksRepository(
    private val client: ApiClient,
    private val paging: ProductPaging,
) : ClubBooksApi {
    override suspend fun listPastReadReviews(
        clubId: String,
        pageLimit: Int,
    ): List<PastReadReview> {
        require(pageLimit > 0) { "pageLimit must be positive" }
        val maximumPages = pageLimit.coerceAtMost(MAX_PAGES)
        val reviews = mutableListOf<PastReadReview>()
        val seenItemIdentities = mutableSetOf<String>()
        var page = 1
        var response: PastReadReviewsResponse
        do {
            response = client.executeDecoded(
                OperationId.LIST_PAST_READ_REVIEWS,
                pathParameters = mapOf("clubId" to clubId),
                queryParameters = listOf("page" to page.toString(), "limit" to "100"),
            )
            if (response.page != page) {
                throw ProductPaginationException("listPastReadReviews returned page ${response.page}; expected $page")
            }
            paging.validatePageProgress(
                "listPastReadReviews",
                page,
                response.reviews,
                seenItemIdentities,
            ) { review -> "${review.clubBookId}:${review.membershipId}" }
            reviews += response.reviews
            if (response.hasNextPage && response.reviews.isEmpty()) {
                throw ProductPaginationException("listPastReadReviews returned an empty page with hasNextPage=true")
            }
            if (response.hasNextPage && page == maximumPages) {
                throw ProductPaginationException("listPastReadReviews exceeded the $MAX_PAGES page safety limit")
            }
            page += 1
        } while (response.hasNextPage && page <= maximumPages)
        return reviews
    }

    override suspend fun listClubBooks(id: String, pageLimit: Int): ClubBooksResponse {
        require(pageLimit > 0) { "pageLimit must be positive" }
        val maximumPages = pageLimit.coerceAtMost(MAX_PAGES)
        val books = mutableListOf<ClubBook>()
        val seenItemIdentities = mutableSetOf<String>()
        var page = 1
        var response: ClubBooksResponse
        do {
            response = client.executeDecoded(
                OperationId.LIST_CLUB_BOOKS,
                pathParameters = mapOf("clubId" to id),
                queryParameters = listOf("page" to page.toString(), "limit" to "100"),
            )
            if (response.page != page) {
                throw ProductPaginationException("listClubBooks returned page ${response.page}; expected $page")
            }
            paging.validatePageProgress("listClubBooks", page, response.clubBooks, seenItemIdentities, ClubBook::id)
            books += response.clubBooks
            if (response.hasNextPage && response.clubBooks.isEmpty()) {
                throw ProductPaginationException("listClubBooks returned an empty page with hasNextPage=true")
            }
            if (response.hasNextPage && page == maximumPages) {
                throw ProductPaginationException("listClubBooks exceeded the $MAX_PAGES page safety limit")
            }
            page += 1
        } while (response.hasNextPage && page <= maximumPages)
        return response.copy(clubBooks = books, page = 1, hasNextPage = false)
    }

    override suspend fun createClubBook(
        clubId: String,
        source: String,
        externalId: String,
        mutationId: String,
    ): ClubBook = client.executeDecoded(
        OperationId.CREATE_CLUB_BOOK,
        pathParameters = mapOf("clubId" to clubId),
        jsonBody = body(
            "source" to JsonPrimitive(source),
            "externalId" to JsonPrimitive(externalId),
            "clientMutationId" to JsonPrimitive(mutationId),
        ),
    )

    override suspend fun createPastReadClubBook(
        clubId: String,
        source: String,
        externalId: String,
        mutationId: String,
        memberCompletionSelection: String,
        notReadMembershipIds: List<String>,
        readOn: PartialDate?,
        rereadMembershipIds: List<String>,
    ): ClubBook = client.executeDecoded(
        OperationId.CREATE_PAST_READ_CLUB_BOOK,
        pathParameters = mapOf("clubId" to clubId),
        jsonBody = buildJsonObject {
            require(memberCompletionSelection in setOf("all_read", "some_not_read")) {
                "unsupported member completion selection"
            }
            if (memberCompletionSelection == "some_not_read") {
                require(notReadMembershipIds.isNotEmpty()) { "some_not_read requires members" }
            }
            readOn?.let {
                require(it.isSelectable()) { "readOn cannot be in the future" }
                put("readOn", it.wireValue)
                put("readOnPrecision", it.precision.wireValue)
            }
            put("source", source)
            put("externalId", externalId)
            put("memberCompletion", buildJsonObject {
                put("selection", memberCompletionSelection)
                if (memberCompletionSelection == "some_not_read") {
                    put("notReadMembershipIds", JsonArray(notReadMembershipIds.distinct().map(::JsonPrimitive)))
                }
            })
            if (rereadMembershipIds.isNotEmpty()) {
                put("rereadMembershipIds", JsonArray(rereadMembershipIds.distinct().map(::JsonPrimitive)))
            }
            put("clientMutationId", mutationId)
        }.toString(),
    )

    override suspend fun resolvePastReadReview(
        clubId: String,
        clubBookId: String,
        outcome: String,
        mutationId: String,
    ): PastReadReview = client.executeDecoded(
        OperationId.RESOLVE_PAST_READ_REVIEW,
        pathParameters = mapOf("clubId" to clubId, "clubBookId" to clubBookId),
        jsonBody = buildJsonObject {
            require(outcome in setOf("read", "not_read")) { "unsupported Past Read outcome" }
            put("outcome", outcome)
            put("clientMutationId", mutationId)
        }.toString(),
    )

    override suspend fun finishClubBook(
        clubId: String,
        clubBookId: String,
        mutationId: String,
    ): ClubBook = client.executeDecoded(
        OperationId.FINISH_CLUB_BOOK,
        pathParameters = mapOf("clubId" to clubId, "clubBookId" to clubBookId),
        jsonBody = mutationBody(mutationId),
    )

    override suspend fun extendClubBookGrace(
        clubId: String,
        clubBookId: String,
        mutationId: String,
    ): ClubBook = client.executeDecoded(
        OperationId.EXTEND_CLUB_BOOK_GRACE,
        pathParameters = mapOf("clubId" to clubId, "clubBookId" to clubBookId),
        jsonBody = mutationBody(mutationId),
    )

    override suspend fun mutateClubBook(
        clubId: String,
        clubBookId: String,
        mutation: ClubBookMutation,
        mutationId: String,
    ): ClubBook = client.executeDecoded(
        mutation.operation,
        pathParameters = mapOf("clubId" to clubId, "clubBookId" to clubBookId),
        jsonBody = mutationBody(mutationId),
    )

    override suspend fun deleteClubBook(clubId: String, clubBookId: String, mutationId: String): Unit =
        client.executeEmpty(
            OperationId.DELETE_CLUB_BOOK,
            pathParameters = mapOf("clubId" to clubId, "clubBookId" to clubBookId),
            jsonBody = mutationBody(mutationId),
        )

    override suspend fun sharedClubBook(
        clubId: String,
        clubBookId: String,
    ): List<SharedClubBookEntry> {
        val shared = client.executeDecoded<List<SharedClubBookEntry>>(
            OperationId.LIST_CLUB_BOOK_SHARED,
            pathParameters = mapOf("clubId" to clubId, "clubBookId" to clubBookId),
        )
        val annotations = listClubBookAnnotations(clubId, clubBookId)
        val annotationsByMembership = annotations.groupBy(SharedClubBookAnnotation::membershipId)
        val sharedMemberships = shared.mapTo(mutableSetOf(), SharedClubBookEntry::membershipId)

        val merged = shared.map { member ->
            val memberAnnotations = annotationsByMembership[member.membershipId].orEmpty()
            val profile = memberAnnotations.firstOrNull { it.profileRestricted }?.user
                ?: memberAnnotations.firstOrNull()?.user
            val notesRestricted = member.notesRestricted || memberAnnotations.any { it.notesRestricted }
            member.copy(
                user = profile ?: member.user,
                notes = memberAnnotations.filter { !it.notesRestricted }.mapNotNull { it.text },
                notesRestricted = notesRestricted,
                annotations = memberAnnotations,
            )
        }.toMutableList()

        // An annotation author can be absent from shared metadata (for example, a
        // restricted member with no active ClubReading). Preserve the note and identity
        // while leaving rating and progress unknown instead of inventing values.
        val unknownMemberships = annotations
            .asSequence()
            .map(SharedClubBookAnnotation::membershipId)
            .filterNot(sharedMemberships::contains)
            .distinct()
        unknownMemberships.forEach { membershipId ->
            val memberAnnotations = annotationsByMembership[membershipId].orEmpty()
            val first = memberAnnotations.firstOrNull() ?: return@forEach
            merged += SharedClubBookEntry(
                membershipId = membershipId,
                user = memberAnnotations.firstOrNull { it.profileRestricted }?.user ?: first.user,
                rating = null,
                notes = memberAnnotations.filter { !it.notesRestricted }.mapNotNull { it.text },
                trackedPages = null,
                notesRestricted = memberAnnotations.any { it.notesRestricted },
                annotations = memberAnnotations,
            )
        }

        return merged
    }

    override suspend fun listClubBookAnnotations(
        clubId: String,
        clubBookId: String,
        pageLimit: Int,
    ): List<SharedClubBookAnnotation> = paging.allPages(
        operation = OperationId.LIST_CLUB_BOOK_ANNOTATIONS,
        pathParameters = mapOf("clubId" to clubId, "clubBookId" to clubBookId),
        pageLimit = pageLimit,
        itemIdentity = SharedClubBookAnnotation::annotationId,
    )
}
