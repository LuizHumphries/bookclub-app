package com.bookclub.app.feature.userbook.services

import com.bookclub.app.feature.userbook.models.APIUserBookAnnotation

internal suspend fun UserBookService.listAnnotations(
    userBookId: String,
    pageLimit: Int = 1_000,
): List<APIUserBookAnnotation> = annotationRequests.listUserBookAnnotations(userBookId, pageLimit)

internal suspend fun UserBookService.createAnnotation(
    userBookId: String,
    text: String,
    mutationID: String,
    sharedWithCommunity: Boolean = false,
): APIUserBookAnnotation = annotationRequests.createAnnotation(
    userBookId = userBookId,
    text = text,
    sharedWithCommunity = sharedWithCommunity,
    mutationId = mutationID,
)

internal suspend fun UserBookService.updateAnnotation(
    userBookId: String,
    annotationID: String,
    text: String? = null,
    sharedWithCommunity: Boolean? = null,
    mutationID: String,
): APIUserBookAnnotation = annotationRequests.updateAnnotation(
    userBookId = userBookId,
    annotationId = annotationID,
    text = text,
    sharedWithCommunity = sharedWithCommunity,
    mutationId = mutationID,
)

internal suspend fun UserBookService.deleteAnnotation(userBookId: String, annotationID: String, mutationID: String) =
    annotationRequests.deleteAnnotation(userBookId, annotationID, mutationID)
