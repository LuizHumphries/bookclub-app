package com.bookclub.app.core.product.userbook

import com.bookclub.app.feature.badges.models.*

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.network.executeDecoded
import com.bookclub.app.core.network.executeEmpty
import com.bookclub.app.core.product.ProductPaging
import com.bookclub.app.core.product.ProductRepository.Companion.MAX_PAGES
import com.bookclub.app.core.product.ProductRepository.Companion.mutationId
import com.bookclub.app.core.product.badges.*
import com.bookclub.app.core.product.catalog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.communitynotes.*
import com.bookclub.app.core.product.mutationBody
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.sharedreading.*
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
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
    ): List<UserBookAnnotation> = paging.allPages(
        operation = OperationId.LIST_USER_BOOK_ANNOTATIONS,
        pathParameters = mapOf("userBookId" to userBookId),
        pageLimit = pageLimit,
        itemIdentity = UserBookAnnotation::annotationId,
    )

    override suspend fun createUserBookAnnotation(
        userBookId: String,
        text: String?,
        reaction: String?,
        audience: UserBookAnnotationAudience,
        page: Int?,
        readingRecordId: String?,
        sharedWithCommunity: Boolean,
        kind: String,
        mutationId: String,
    ): UserBookAnnotation {
        require(kind == AnnotationKind.NOTE || kind == AnnotationKind.REVIEW) { "annotation kind is unknown" }
        val trimmedText = text?.trim()?.takeIf(String::isNotEmpty)
        val normalizedReaction = reaction?.trim()?.takeIf(String::isNotEmpty)
        require(trimmedText != null || normalizedReaction != null) { "annotation needs text or reaction" }
        val isReview = kind == AnnotationKind.REVIEW
        require(!isReview || trimmedText != null) { "a review needs text" }
        require(
            trimmedText == null ||
                trimmedText.hasAtMostCodePoints(
                    if (isReview) AnnotationKind.REVIEW_MAX_CODE_POINTS else AnnotationKind.NOTE_MAX_CODE_POINTS,
                ),
        ) { "annotation text is too long" }
        require(normalizedReaction == null || normalizedReaction in setOf("excited", "moved", "surprised", "confused", "sad")) {
            "annotation reaction is not supported"
        }
        require(audience.visibility != UserBookAnnotationVisibility.Unknown) { "annotation audience is unknown" }
        require(page == null || page >= 0) { "annotation page must be non-negative" }
        require(page != null || readingRecordId == null) { "whole-book annotation cannot include a reading record" }
        require(page == null || !readingRecordId.isNullOrBlank()) { "page annotation needs a reading record" }
        require(!sharedWithCommunity || audience.visibility != UserBookAnnotationVisibility.Private) {
            "a private note cannot be shared with the community"
        }
        return client.executeDecoded(
            operation = OperationId.CREATE_USER_BOOK_ANNOTATION,
            pathParameters = mapOf("userBookId" to userBookId),
            jsonBody = buildJsonObject {
                trimmedText?.let { put("text", it) }
                normalizedReaction?.let { put("reaction", it) }
                if (isReview) put("kind", kind)
                put("visibility", audience.visibility.wireValue)
                put("clubBookIds", JsonArray(audience.canonicalClubBookIds.map(::JsonPrimitive)))
                page?.let { put("page", it) }
                readingRecordId?.let { put("readingRecordId", it) }
                if (sharedWithCommunity) put("sharedWithCommunity", true)
                put("clientMutationId", mutationId)
            }.toString(),
        )
    }

    override suspend fun createPrivateUserBookAnnotation(
        userBookId: String,
        text: String,
        mutationId: String,
    ): UserBookAnnotation = createUserBookAnnotation(
        userBookId = userBookId,
        text = text,
        audience = UserBookAnnotationAudience.Private,
        mutationId = mutationId,
    )

    override suspend fun updateUserBookAnnotation(
        userBookId: String,
        annotationId: String,
        text: String,
        audience: UserBookAnnotationAudience?,
        mutationId: String,
    ): UserBookAnnotation = updateUserBookAnnotation(
        userBookId = userBookId,
        annotationId = annotationId,
        text = AnnotationPatch.Value(text),
        audience = audience,
        mutationId = mutationId,
    )

    /**
     * PATCH accepts omission, an explicit null, or a replacement for both optional
     * annotation fields. Keeping this at the repository boundary avoids placeholder
     * text and lets reaction deletion preserve attached commentary.
     */
    override suspend fun updateUserBookAnnotation(
        userBookId: String,
        annotationId: String,
        text: AnnotationPatch,
        reaction: AnnotationPatch,
        audience: UserBookAnnotationAudience?,
        sharedWithCommunity: Boolean?,
        mutationId: String,
    ): UserBookAnnotation = client.executeDecoded(
        operation = OperationId.UPDATE_USER_BOOK_ANNOTATION,
        pathParameters = mapOf("userBookId" to userBookId, "annotationId" to annotationId),
        jsonBody = buildJsonObject {
            when (text) {
                AnnotationPatch.Omit -> Unit
                AnnotationPatch.Null -> put("text", JsonNull)
                is AnnotationPatch.Value -> put("text", text.value)
            }
            when (reaction) {
                AnnotationPatch.Omit -> Unit
                AnnotationPatch.Null -> put("reaction", JsonNull)
                is AnnotationPatch.Value -> put("reaction", reaction.value)
            }
            audience?.let {
                put("visibility", it.visibility.wireValue)
                put("clubBookIds", JsonArray(it.canonicalClubBookIds.map(::JsonPrimitive)))
            }
            sharedWithCommunity?.let { put("sharedWithCommunity", it) }
            put("clientMutationId", mutationId)
        }.toString(),
    )

    override suspend fun deleteUserBookAnnotation(
        userBookId: String,
        annotationId: String,
        mutationId: String,
    ): Unit = client.executeEmpty(
        operation = OperationId.DELETE_USER_BOOK_ANNOTATION,
        pathParameters = mapOf("userBookId" to userBookId, "annotationId" to annotationId),
        jsonBody = mutationBody(mutationId),
    )
}
