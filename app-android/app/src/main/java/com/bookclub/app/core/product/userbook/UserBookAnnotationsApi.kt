package com.bookclub.app.core.product.userbook

import com.bookclub.app.core.product.ProductRepository.Companion.MAX_PAGES
import com.bookclub.app.core.product.ProductRepository.Companion.mutationId
import com.bookclub.app.core.product.catalog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.communitynotes.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.sharedreading.*

interface UserBookAnnotationsApi {
    suspend fun listUserBookAnnotations(
        userBookId: String,
        pageLimit: Int = MAX_PAGES,
    ): List<UserBookAnnotation>

    suspend fun createUserBookAnnotation(
        userBookId: String,
        text: String? = null,
        reaction: String? = null,
        audience: UserBookAnnotationAudience = UserBookAnnotationAudience.AllClubs,
        page: Int? = null,
        readingRecordId: String? = null,
        sharedWithCommunity: Boolean = false,
        kind: String = AnnotationKind.NOTE,
        mutationId: String = mutationId(),
    ): UserBookAnnotation

    suspend fun createPrivateUserBookAnnotation(
        userBookId: String,
        text: String,
        mutationId: String = mutationId(),
    ): UserBookAnnotation

    suspend fun updateUserBookAnnotation(
        userBookId: String,
        annotationId: String,
        text: String,
        audience: UserBookAnnotationAudience? = null,
        mutationId: String = mutationId(),
    ): UserBookAnnotation

    /**
     * PATCH accepts omission, an explicit null, or a replacement for both optional
     * annotation fields. Keeping this at the repository boundary avoids placeholder
     * text and lets reaction deletion preserve attached commentary.
     */
    suspend fun updateUserBookAnnotation(
        userBookId: String,
        annotationId: String,
        text: AnnotationPatch = AnnotationPatch.Omit,
        reaction: AnnotationPatch = AnnotationPatch.Omit,
        audience: UserBookAnnotationAudience? = null,
        sharedWithCommunity: Boolean? = null,
        mutationId: String = mutationId(),
    ): UserBookAnnotation

    suspend fun deleteUserBookAnnotation(
        userBookId: String,
        annotationId: String,
        mutationId: String = mutationId(),
    ): Unit
}
