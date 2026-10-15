package com.bookclub.app.feature.userbook.state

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

    fun setBookNotes(userBookId: String, notes: List<String>) {
        setBookNotesAudience(userBookId, notes, UserBookAnnotationAudience.AllClubs)
    }

    fun setBookNotesAudience(
        userBookId: String,
        notes: List<String>,
        audience: UserBookAnnotationAudience,
        sharedWithCommunity: Boolean = false,
    ) {
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId }
        if (entry?.userBook?.annotations == null) return
        val current = entry.notes
        if (notes.size == current.size + 1 && notes.dropLast(1) == current) {
            addBookNote(userBookId, notes.last(), audience, sharedWithCommunity)
        }
    }

    /** A book has at most one review; the composer hides the option once one exists. */
    fun addBookReview(
        userBookId: String,
        text: String,
        audience: UserBookAnnotationAudience = UserBookAnnotationAudience.AllClubs,
        sharedWithCommunity: Boolean = false,
    ) {
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId }
        if (entry?.userBook?.annotations == null) return
        addBookNote(userBookId, text, audience, sharedWithCommunity, AnnotationKind.REVIEW)
    }

    private fun addBookNote(
        userBookId: String,
        text: String,
        audience: UserBookAnnotationAudience = UserBookAnnotationAudience.AllClubs,
        sharedWithCommunity: Boolean = false,
        kind: String = AnnotationKind.NOTE,
    ) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || userBookId in mutableState.value.product.library.mutatingIds) return
        // A private note is never shared; the flag is dropped rather than sent and rejected.
        val shares = sharedWithCommunity && audience.visibility.isSharableWithCommunity
        val intent = userBookAnnotationCreateIntent(
            userBookId,
            trimmed,
            (if (shares) "${audience.mutationKey}:community" else audience.mutationKey) +
                if (kind == AnnotationKind.REVIEW) ":review" else "",
        )
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.createUserBookAnnotation(
                    userBookId = userBookId,
                    text = trimmed,
                    audience = audience,
                    sharedWithCommunity = shares,
                    kind = kind,
                    mutationId = mutationId,
                )
            }.onSuccess { annotation ->
                mutationIntents.complete(intent)
                annotationWriter.applyAnnotation(userBookId, annotation)
                val audienceLabel = when (audience.visibility) {
                    com.bookclub.app.core.product.userbook.UserBookAnnotationVisibility.Private ->
                        copy.text("bookNoteAudiencePrivate", mutableState.value.language)
                    com.bookclub.app.core.product.userbook.UserBookAnnotationVisibility.Club ->
                        copy.text("bookNoteAudiencePerClub", mutableState.value.language)
                    else -> copy.text("bookNoteAudienceAllClubs", mutableState.value.language)
                }
                finishLibraryMutation(
                    userBookId,
                    copy.text(
                        "bookNoteSaved",
                        mutableState.value.language,
                        parameters = mapOf("audience" to audienceLabel),
                    ),
                )
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                if (kind == AnnotationKind.REVIEW && isReviewAlreadyExists(error)) {
                    // Another device already wrote the review: pull it in and offer to edit it.
                    sessionRunCatching { productRepository.listUserBookAnnotations(userBookId) }
                        .onSuccess { annotations -> annotations.forEach { annotationWriter.applyAnnotation(userBookId, it) } }
                    setLibraryError(userBookId, copy.text("bookReviewExists", mutableState.value.language))
                    mutableState.update { current ->
                        val library = current.product.library
                        current.copy(product = current.product.copy(
                            library = library.copy(reviewConflictIds = library.reviewConflictIds + userBookId),
                        ))
                    }
                } else {
                    setLibraryError(userBookId, error, "bookUpdateFailed")
                    showToast("bookUpdateFailed")
                }
            }
        }
    }

    private fun isReviewAlreadyExists(error: Throwable): Boolean =
        ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)
            ?.code?.rawValue == "REVIEW_ALREADY_EXISTS"

    /** Replaces the text of the viewer's own review; the audience is left as saved. */
    fun updateBookReviewText(userBookId: String, annotationId: String, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || userBookId in mutableState.value.product.library.mutatingIds) return
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId } ?: return
        if (entry.noteAnnotations.none { it.annotationId == annotationId && it.isReview }) return
        val intent = userBookAnnotationUpdateIntent(userBookId, annotationId, "text:${trimmed.hashCode()}")
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.updateUserBookAnnotation(
                    userBookId = userBookId,
                    annotationId = annotationId,
                    text = trimmed,
                    mutationId = mutationId,
                )
            }.onSuccess { updated ->
                mutationIntents.complete(intent)
                annotationWriter.applyAnnotation(userBookId, updated)
                finishLibraryMutation(userBookId, copy.text("clubVaultReviewUpdated", mutableState.value.language))
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                setLibraryError(userBookId, error, "bookNotePrivacySaveFailed")
                showToast("bookNotePrivacySaveFailed")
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

    /**
     * Applies the note audience editor in one library mutation: the audience (when changed) and the anonymous book-page flag in a single PATCH, so a failure cannot leave the privacy
     * choice half applied.
     */
    fun updateBookNoteAudienceAndSharing(
        userBookId: String,
        annotationId: String,
        audience: UserBookAnnotationAudience?,
        sharedWithCommunity: Boolean?,
    ) {
        if (audience == null && sharedWithCommunity == null) return
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId } ?: return
        if (entry.noteAnnotations.none { it.annotationId == annotationId }) return
        val intent = userBookAnnotationUpdateIntent(
            userBookId,
            annotationId,
            listOfNotNull(audience?.mutationKey, sharedWithCommunity?.let { "community:$it" }).joinToString(":"),
        )
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching {
                val updated = productRepository.updateUserBookAnnotation(
                    userBookId = userBookId,
                    annotationId = annotationId,
                    text = com.bookclub.app.core.product.userbook.AnnotationPatch.Omit,
                    reaction = com.bookclub.app.core.product.userbook.AnnotationPatch.Omit,
                    audience = audience,
                    sharedWithCommunity = sharedWithCommunity,
                    mutationId = mutationId,
                )
                mutationIntents.complete(intent)
                annotationWriter.applyAnnotation(userBookId, updated)
            }.onSuccess {
                finishLibraryMutation(userBookId, copy.text("bookNotePrivacySaved", mutableState.value.language))
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                setLibraryError(userBookId, error, "bookNotePrivacySaveFailed")
                showToast("bookNotePrivacySaveFailed")
            }
        }
    }

    /** PATCHes only the flag, so text and audience are untouched. The accepted response replaces the note. */
    fun setBookNoteSharedWithCommunity(userBookId: String, annotationId: String, shared: Boolean) {
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId } ?: return
        val annotation = entry.noteAnnotations.firstOrNull { it.annotationId == annotationId } ?: return
        if (shared && !annotation.canShareWithCommunity) return
        val intent = userBookAnnotationUpdateIntent(userBookId, annotationId, "community:$shared")
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.updateUserBookAnnotation(
                    userBookId = userBookId,
                    annotationId = annotationId,
                    sharedWithCommunity = shared,
                    mutationId = mutationId,
                )
            }.onSuccess { updated ->
                mutationIntents.complete(intent)
                annotationWriter.applyAnnotation(userBookId, updated)
                finishLibraryMutation(userBookId, null)
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                setLibraryError(userBookId, error, "shareWithCommunityFailed")
                showToast("shareWithCommunityFailed")
            }
        }
    }

    fun deleteBookNote(userBookId: String, deletion: BookNoteDeletion) {
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId }
        if (entry?.userBook?.annotations == null) return
        val currentNotes = entry.notes
        // A review is not in the notes list, so only a note's snapshot is validated.
        val deletesReview = entry.noteAnnotations.any { it.annotationId == deletion.annotationId && it.isReview }
        if ((!deletesReview && deletion.remainingNotes(currentNotes) == null) || deletion.annotationId.isNullOrBlank()) {
            setLibraryError(userBookId, copy.text("bookNoteDeleteFailed", mutableState.value.language))
            showToast("bookNoteDeleteFailed")
            return
        }
        val annotationId = deletion.annotationId ?: return
        val intent = userBookAnnotationDeleteIntent(userBookId, annotationId)
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.deleteUserBookAnnotation(userBookId, annotationId, mutationId)
            }.onSuccess {
                mutationIntents.complete(intent)
                annotationWriter.removeAnnotation(userBookId, annotationId)
                finishLibraryMutation(userBookId, copy.text("bookNoteDeleted", mutableState.value.language))
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                setLibraryError(userBookId, error, "bookNoteDeleteFailed")
                showToast("bookNoteDeleteFailed")
            }
        }
    }
}
