package com.bookclub.app.core.product.userbook

import com.bookclub.app.feature.userbook.models.APIUserBookAnnotation
import com.bookclub.app.core.product.ProductRepository.Companion.MAX_PAGES
import com.bookclub.app.core.product.ProductRepository.Companion.mutationId

interface UserBookAnnotationsApi {
    suspend fun listUserBookAnnotations(
        userBookId: String,
        pageLimit: Int = MAX_PAGES,
    ): List<APIUserBookAnnotation>

    suspend fun createAnnotation(
        userBookId: String,
        text: String,
        sharedWithCommunity: Boolean,
        mutationId: String = mutationId(),
    ): APIUserBookAnnotation

    suspend fun updateAnnotation(
        userBookId: String,
        annotationId: String,
        text: String? = null,
        sharedWithCommunity: Boolean? = null,
        mutationId: String = mutationId(),
    ): APIUserBookAnnotation

    suspend fun deleteAnnotation(
        userBookId: String,
        annotationId: String,
        mutationId: String = mutationId(),
    ): Unit
}
