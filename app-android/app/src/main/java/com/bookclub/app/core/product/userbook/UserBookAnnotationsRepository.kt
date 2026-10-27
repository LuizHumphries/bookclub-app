package com.bookclub.app.core.product.userbook

import com.bookclub.app.feature.userbook.models.APIUserBookAnnotation

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.network.executeDecoded
import com.bookclub.app.core.network.executeEmpty
import com.bookclub.app.core.product.ProductPaging
import com.bookclub.app.core.product.ProductRepository.Companion.MAX_PAGES
import com.bookclub.app.core.product.ProductRepository.Companion.mutationId
import com.bookclub.app.feature.userbook.models.UserBookAnnotationKind
import com.bookclub.app.core.product.badges.*
import com.bookclub.app.core.product.catalog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.communitynotes.*
import com.bookclub.app.core.product.mutationBody
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.sharedreading.*
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

internal class UserBookAnnotationsRepository(
    private val client: ApiClient,
    private val paging: ProductPaging,
) : UserBookAnnotationsApi {
    override suspend fun listUserBookAnnotations(
        userBookId: String,
        pageLimit: Int,
    ): List<APIUserBookAnnotation> = paging.allPages(
        operation = OperationId.LIST_USER_BOOK_ANNOTATIONS,
        pathParameters = mapOf("userBookId" to userBookId),
        pageLimit = pageLimit,
        itemIdentity = APIUserBookAnnotation::annotationId,
    )

    override suspend fun createAnnotation(
        userBookId: String,
        text: String,
        sharedWithCommunity: Boolean,
        mutationId: String,
    ): APIUserBookAnnotation {
        val trimmedText = text.trim()
        require(trimmedText.isNotEmpty()) { "a review needs text" }
        require(trimmedText.codePointCount(0, trimmedText.length) <= UserBookAnnotationKind.reviewLimit) {
            "review text is too long"
        }
        return client.executeDecoded(
            operation = OperationId.CREATE_USER_BOOK_ANNOTATION,
            pathParameters = mapOf("userBookId" to userBookId),
            jsonBody = buildJsonObject {
                put("kind", UserBookAnnotationKind.REVIEW.rawValue)
                put("text", trimmedText)
                put("visibility", UserBookAnnotationVisibility.AllClubs.wireValue)
                put("clubBookIds", JsonArray(emptyList()))
                if (sharedWithCommunity) put("sharedWithCommunity", true)
                put("clientMutationId", mutationId)
            }.toString(),
        )
    }

    override suspend fun updateAnnotation(
        userBookId: String,
        annotationId: String,
        text: String?,
        sharedWithCommunity: Boolean?,
        mutationId: String,
    ): APIUserBookAnnotation = client.executeDecoded(
        operation = OperationId.UPDATE_USER_BOOK_ANNOTATION,
        pathParameters = mapOf("userBookId" to userBookId, "annotationId" to annotationId),
        jsonBody = buildJsonObject {
            text?.let { put("text", it) }
            sharedWithCommunity?.let { put("sharedWithCommunity", it) }
            put("clientMutationId", mutationId)
        }.toString(),
    )

    override suspend fun deleteAnnotation(
        userBookId: String,
        annotationId: String,
        mutationId: String,
    ): Unit = client.executeEmpty(
        operation = OperationId.DELETE_USER_BOOK_ANNOTATION,
        pathParameters = mapOf("userBookId" to userBookId, "annotationId" to annotationId),
        jsonBody = mutationBody(mutationId),
    )
}
