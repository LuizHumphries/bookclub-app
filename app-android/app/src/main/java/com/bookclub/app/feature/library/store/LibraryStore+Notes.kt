package com.bookclub.app.feature.library.store

import com.bookclub.app.feature.library.models.BookReviewError
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.userbook.models.APIUserBookAnnotation
import com.bookclub.app.core.auth.pendingmutations.PendingMutationIntentDescriptor
import com.bookclub.app.core.product.userbook.UserBookAnnotationAudience
import com.bookclub.app.feature.userbook.services.createAnnotation
import com.bookclub.app.feature.userbook.services.deleteAnnotation
import com.bookclub.app.feature.userbook.services.listAnnotations
import com.bookclub.app.feature.userbook.services.updateAnnotation
import com.bookclub.app.feature.userbook.services.updatePlannedYear
import com.bookclub.app.feature.userbook.services.updateRating

suspend fun LibraryStore.setRating(rating: Double?, forID: String): LibraryBook? {
    val service = service ?: return null
    val session = sessionGeneration
    val accountID = activeAccountID
    val key = "user-book-rating:$forID:${rating?.toString() ?: "nil"}"
    val updated = try {
        service.updateRating(forID, rating, mutationID(key))
    } catch (error: Throwable) {
        if (isCurrentSession(session, accountID)) settleFailedMutation(key, error)
        throw error
    }
    if (!isCurrentSession(session, accountID)) return null
    completeMutation(key)
    val generation = acceptPersonalMutationBoundary()
    val applied = apply(updated)
    applied?.let { refreshClubProjectionsAfterLibraryMutation(it.book, generation) }
    return applied
}

suspend fun LibraryStore.setPlannedYear(year: Int?, forID: String): LibraryBook? {
    val service = service ?: return null
    val session = sessionGeneration
    val accountID = activeAccountID
    val key = "user-book-planned-year:$forID:${year?.toString() ?: "nil"}"
    val updated = try {
        service.updatePlannedYear(forID, year, mutationID(key))
    } catch (error: Throwable) {
        if (isCurrentSession(session, accountID)) settleFailedMutation(key, error)
        throw error
    }
    if (!isCurrentSession(session, accountID)) return null
    completeMutation(key)
    acceptPersonalMutationBoundary()
    return apply(updated)
}

suspend fun LibraryStore.addReview(
    text: String,
    forID: String,
    sharedWithCommunity: Boolean = false,
): LibraryBook? {
    val current = book(forID)
    val service = service
    if (current?.userBook?.annotations == null || service == null) throw BookReviewError.Unavailable
    val trimmed = text.trim()
    if (trimmed.isEmpty()) throw BookReviewError.Unavailable
    if (current.reviewAnnotation != null) throw BookReviewError.ReviewAlreadyExists
    val session = sessionGeneration
    val accountID = activeAccountID
    val intent = PendingMutationIntentDescriptor.sensitive(
        operation = "user-book.annotation.create",
        target = forID,
        payload = "${UserBookAnnotationAudience.AllClubs.mutationKey}" +
            (if (sharedWithCommunity) ":community" else "") + ":review:$trimmed",
    )
    val annotation = try {
        service.createAnnotation(forID, trimmed, mutationID(intent), sharedWithCommunity)
    } catch (error: Throwable) {
        if (isCurrentSession(session, accountID)) settleFailedMutation(intent, error)
        throw error
    }
    if (!isCurrentSession(session, accountID)) return null
    completeMutation(intent)
    val generation = acceptPersonalMutationBoundary()
    val applied = apply(annotation, forID)
    applied?.let { refreshClubProjectionsAfterLibraryMutation(it.book, generation) }
    return applied
}

suspend fun LibraryStore.updateReview(
    text: String,
    sharedWithCommunity: Boolean,
    annotationID: String,
    forID: String,
): LibraryBook? {
    val current = book(forID)
    val annotation = current?.reviewAnnotation?.takeIf { it.annotationId == annotationID }
    val service = service
    if (annotation == null || service == null) throw BookReviewError.Unavailable
    val trimmed = text.trim()
    val codePoints = trimmed.codePointCount(0, trimmed.length)
    if (trimmed.isEmpty() || codePoints > annotation.characterLimit) throw BookReviewError.Unavailable
    val session = sessionGeneration
    val accountID = activeAccountID
    val intent = PendingMutationIntentDescriptor.sensitive(
        operation = "user-book.annotation.update",
        target = forID,
        payload = "$annotationID:text:$trimmed:community:$sharedWithCommunity",
    )
    val updated = try {
        service.updateAnnotation(
            userBookId = forID,
            annotationID = annotationID,
            text = trimmed,
            sharedWithCommunity = sharedWithCommunity.takeIf { it != annotation.sharedWithCommunity },
            mutationID = mutationID(intent),
        )
    } catch (error: Throwable) {
        if (isCurrentSession(session, accountID)) settleFailedMutation(intent, error)
        throw error
    }
    if (!isCurrentSession(session, accountID)) return null
    completeMutation(intent)
    val generation = acceptPersonalMutationBoundary()
    val applied = apply(updated, forID)
    applied?.let { refreshClubProjectionsAfterLibraryMutation(it.book, generation) }
    return applied
}

suspend fun LibraryStore.deleteReview(annotationID: String, forID: String) {
    val current = book(forID)
    val service = service
    if (current?.reviewAnnotation?.annotationId != annotationID || service == null) {
        throw BookReviewError.NotesChanged
    }
    val session = sessionGeneration
    val accountID = activeAccountID
    val intent = PendingMutationIntentDescriptor.safe(
        operation = "user-book.annotation.delete",
        target = "$forID/$annotationID",
    )
    try {
        service.deleteAnnotation(forID, annotationID, mutationID(intent))
    } catch (error: Throwable) {
        if (isCurrentSession(session, accountID)) settleFailedMutation(intent, error)
        throw error
    }
    if (!isCurrentSession(session, accountID)) return
    completeMutation(intent)
    val generation = acceptPersonalMutationBoundary()
    val annotations: List<APIUserBookAnnotation> = book(forID)?.noteAnnotations.orEmpty()
        .filterNot { it.annotationId == annotationID }
    val applied = apply(annotations, forID)
    applied?.let { refreshClubProjectionsAfterLibraryMutation(it.book, generation) }
}

suspend fun LibraryStore.loadBookDetails(forID: String) {
    val original = book(forID)?.userBook ?: return
    val service = service ?: return
    val session = sessionGeneration
    val accountID = activeAccountID
    val annotations = service.listAnnotations(forID)
    if (!isCurrentSession(session, accountID) || book(forID)?.userBook?.annotations != original.annotations) return
    apply(annotations, forID)
}
