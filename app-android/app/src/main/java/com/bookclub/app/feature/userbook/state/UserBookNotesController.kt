package com.bookclub.app.feature.userbook.state

import com.bookclub.app.core.product.userbook.AnnotationPatch
import com.bookclub.app.app.*
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.userbook.*
import com.bookclub.app.feature.library.LibraryHost
import com.bookclub.app.feature.userbook.models.ReviewSaveResult
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class UserBookNotesController(
    private val store: SessionStore,
    private val productRepository: ProductRepository,
    private val copy: ProductCopy,
    private val mutationIntents: MutationIntentStore,
    private val annotationWriter: UserBookAnnotationWriter,
    helpers: SessionHelpers,
    host: LibraryHost,
) : SessionHelpers by helpers, LibraryHost by host {
    private val mutableState = store.mutableState
    private val viewModelScope = store.scope

    /** Creates the book's one Review, or replaces the text and anonymous flag of [annotationId]. */
    fun saveBookReview(
        userBookId: String,
        annotationId: String?,
        text: String,
        sharedWithCommunity: Boolean,
        onResult: (ReviewSaveResult) -> Unit,
    ) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || userBookId in mutableState.value.product.library.mutatingIds) {
            onResult(ReviewSaveResult.Failed)
            return
        }
        val intent = if (annotationId == null) {
            userBookAnnotationCreateIntent(
                userBookId,
                trimmed,
                UserBookAnnotationAudience.AllClubs.mutationKey +
                    (if (sharedWithCommunity) ":community" else "") + ":review",
            )
        } else {
            userBookAnnotationUpdateIntent(
                userBookId,
                annotationId,
                "text:${trimmed.hashCode()}:community:$sharedWithCommunity",
            )
        }
        val mutationId = mutationIdOrNull(intent)
        if (mutationId == null) {
            onResult(ReviewSaveResult.Failed)
            return
        }
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching {
                if (annotationId == null) {
                    productRepository.createUserBookAnnotation(
                        userBookId = userBookId,
                        text = trimmed,
                        audience = UserBookAnnotationAudience.AllClubs,
                        sharedWithCommunity = sharedWithCommunity,
                        kind = AnnotationKind.REVIEW,
                        mutationId = mutationId,
                    )
                } else {
                    productRepository.updateUserBookAnnotation(
                        userBookId = userBookId,
                        annotationId = annotationId,
                        text = AnnotationPatch.Value(trimmed),
                        sharedWithCommunity = sharedWithCommunity,
                        mutationId = mutationId,
                    )
                }
            }.onSuccess { annotation ->
                mutationIntents.complete(intent)
                annotationWriter.applyAnnotation(userBookId, annotation)
                finishLibraryMutation(userBookId, copy.text("savedToast", mutableState.value.language))
                onResult(ReviewSaveResult.Saved)
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                if (isReviewAlreadyExists(error)) {
                    // Another device already wrote the review: pull it in so the editor can offer to edit it.
                    sessionRunCatching { productRepository.listUserBookAnnotations(userBookId) }
                        .onSuccess { annotations -> annotations.forEach { annotationWriter.applyAnnotation(userBookId, it) } }
                    finishLibraryMutation(userBookId, null)
                    onResult(ReviewSaveResult.ReviewExists)
                } else {
                    finishLibraryMutation(userBookId, null)
                    showToast("bookUpdateFailed")
                    onResult(ReviewSaveResult.Failed)
                }
            }
        }
    }

    private fun isReviewAlreadyExists(error: Throwable): Boolean =
        ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)
            ?.code?.rawValue == "REVIEW_ALREADY_EXISTS"

    fun deleteBookReview(userBookId: String, annotationId: String) {
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        val intent = userBookAnnotationDeleteIntent(userBookId, annotationId)
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.deleteUserBookAnnotation(userBookId, annotationId, mutationId)
            }.onSuccess {
                mutationIntents.complete(intent)
                annotationWriter.removeAnnotation(userBookId, annotationId)
                finishLibraryMutation(userBookId, copy.text("bookReviewDeleted", mutableState.value.language))
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                finishLibraryMutation(userBookId, null)
                showToast("bookReviewDeleteFailed")
            }
        }
    }

    fun updateBookNoteAudience(
        userBookId: String,
        annotationId: String,
        audience: UserBookAnnotationAudience,
    ) {
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId }
            ?: return
        val annotation = entry.noteAnnotations.firstOrNull { it.annotationId == annotationId }
            ?: return
        val intent = userBookAnnotationUpdateIntent(userBookId, annotationId, audience.mutationKey)
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.updateUserBookAnnotation(
                    userBookId = userBookId,
                    annotationId = annotationId,
                    text = com.bookclub.app.core.product.userbook.AnnotationPatch.Omit,
                    reaction = com.bookclub.app.core.product.userbook.AnnotationPatch.Omit,
                    audience = audience,
                    mutationId = mutationId,
                )
            }.onSuccess { updated ->
                mutationIntents.complete(intent)
                annotationWriter.applyAnnotation(userBookId, updated)
                finishLibraryMutation(userBookId, copy.text("bookNotePrivacySaved", mutableState.value.language))
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                setLibraryError(userBookId, error, "bookNotePrivacySaveFailed")
                showToast("bookNotePrivacySaveFailed")
            }
        }
    }
}
