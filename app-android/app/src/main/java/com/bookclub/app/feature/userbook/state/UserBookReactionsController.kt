package com.bookclub.app.feature.userbook.state

import com.bookclub.app.app.*
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.userbook.*
import com.bookclub.app.feature.library.LibraryHost
import kotlinx.coroutines.launch

internal class UserBookReactionsController(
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

    /**
     * Creates a reaction annotation using only the documented annotation fields. Whole-book
     * reactions intentionally omit a record; page reactions validate the selected pass and use
     * its server-owned page-count snapshot. The intent descriptor includes every semantic input,
     * so a response-less retry reuses the same id and payload.
     */
    fun saveBookReaction(
        userBookId: String,
        reaction: ReactionKind,
        page: Int?,
        readingRecordId: String?,
        commentary: String?,
        audience: UserBookAnnotationAudience,
    ) {
        val current = mutableState.value
        if (userBookId in current.product.library.mutatingIds) return
        val entry = current.product.library.entries.firstOrNull { it.id == userBookId } ?: return
        if (entry.userBook.annotations == null || reaction is ReactionKind.Unknown) {
            setLibraryError(userBookId, copy.text("reactionsSaveFailed", current.language))
            showToast("reactionsSaveFailed")
            return
        }
        val normalizedCommentary = commentary?.trim()?.takeIf(String::isNotEmpty)
        if (normalizedCommentary != null && !normalizedCommentary.hasAtMostCodePoints(AnnotationKind.NOTE_MAX_CODE_POINTS)) {
            setLibraryError(userBookId, copy.text("reactionsSaveFailed", current.language))
            showToast("reactionsSaveFailed")
            return
        }
        val selectedRecord = if (page != null) {
            if (page < 0 || readingRecordId.isNullOrBlank()) {
                null
            } else {
                (listOfNotNull(entry.currentRecord) + entry.previousReadings)
                    .firstOrNull { it.id == readingRecordId }
            }
        } else {
            null
        }
        if (page != null && (selectedRecord == null || page > selectedRecord.pageCount)) {
            setLibraryError(userBookId, copy.text("reactionsSaveFailed", current.language))
            showToast("reactionsSaveFailed")
            return
        }
        if (page == null && readingRecordId != null) {
            setLibraryError(userBookId, copy.text("reactionsSaveFailed", current.language))
            showToast("reactionsSaveFailed")
            return
        }
        val intent = userBookReactionCreateIntent(
            userBookId = userBookId,
            reaction = reaction.wireValue,
            page = page,
            readingRecordId = selectedRecord?.id,
            commentary = normalizedCommentary,
            audienceKey = audience.mutationKey,
        )
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.createUserBookAnnotation(
                    userBookId = userBookId,
                    text = normalizedCommentary,
                    reaction = reaction.wireValue,
                    audience = audience,
                    page = page,
                    readingRecordId = selectedRecord?.id,
                    mutationId = mutationId,
                )
            }.onSuccess { annotation ->
                mutationIntents.complete(intent)
                annotationWriter.applyAnnotation(userBookId, annotation)
                finishLibraryMutation(userBookId, copy.text("reactionsSaved", mutableState.value.language))
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                setLibraryError(userBookId, error, "reactionsSaveFailed")
                showToast("reactionsSaveFailed")
            }
        }
    }

    /** Removes only a saved reaction; commentary survives through reaction:null. */
    fun deleteBookReaction(userBookId: String, annotationId: String) {
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId } ?: return
        val annotation = entry.noteAnnotations.firstOrNull { it.annotationId == annotationId } ?: return
        val keepsText = !annotation.text.isNullOrBlank()
        val intent = if (keepsText) {
            userBookAnnotationUpdateIntent(userBookId, annotationId, "reaction:null")
        } else {
            userBookAnnotationDeleteIntent(userBookId, annotationId)
        }
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching {
                if (keepsText) {
                    productRepository.updateUserBookAnnotation(
                        userBookId = userBookId,
                        annotationId = annotationId,
                        text = AnnotationPatch.Omit,
                        reaction = AnnotationPatch.Null,
                        mutationId = mutationId,
                    )
                } else {
                    productRepository.deleteUserBookAnnotation(userBookId, annotationId, mutationId)
                    null
                }
            }.onSuccess { updatedOrEmpty ->
                mutationIntents.complete(intent)
                if (keepsText) {
                    updatedOrEmpty?.let { annotationWriter.applyAnnotation(userBookId, it) }
                } else {
                    annotationWriter.removeAnnotation(userBookId, annotationId)
                }
                finishLibraryMutation(userBookId, copy.text("reactionsDeleted", mutableState.value.language))
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                setLibraryError(userBookId, error, "reactionsDeleteFailed")
                showToast("reactionsDeleteFailed")
            }
        }
    }

    /** Hides the viewer's reaction from one ClubBook using the contract-safe audience transform. */
    fun hideBookReactionFromClub(
        userBookId: String,
        annotationId: String,
        clubId: String,
        clubBookId: String,
    ) {
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        val current = mutableState.value
        val entry = current.product.library.entries.firstOrNull { it.id == userBookId } ?: return
        val annotation = entry.noteAnnotations.firstOrNull { it.annotationId == annotationId } ?: return
        val options = current.product.library.annotationAudienceOptions[userBookId].orEmpty()
        val audience = audienceAfterHidingFromClub(
            audience = annotation.audience,
            clubBookId = clubBookId,
            eligibleClubBookIds = options.map(ClubBookAudienceOption::clubBookId),
        ) ?: run {
            setLibraryError(userBookId, copy.text("reactionsHideFailed", current.language))
            showToast("reactionsHideFailed")
            return
        }
        val intent = userBookAnnotationUpdateIntent(userBookId, annotationId, audience.mutationKey)
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.updateUserBookAnnotation(
                    userBookId = userBookId,
                    annotationId = annotationId,
                    text = AnnotationPatch.Omit,
                    reaction = AnnotationPatch.Omit,
                    audience = audience,
                    mutationId = mutationId,
                )
            }.onSuccess { updated ->
                mutationIntents.complete(intent)
                annotationWriter.applyAnnotation(userBookId, updated)
                loadSharedClubBook(clubId, clubBookId, force = true)
                finishLibraryMutation(userBookId, copy.text("reactionsHidden", mutableState.value.language))
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                setLibraryError(userBookId, error, "reactionsHideFailed")
                showToast("reactionsHideFailed")
            }
        }
    }
}
