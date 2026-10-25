package com.bookclub.app.feature.reactions.components

import androidx.compose.runtime.Composable
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubBookAudienceOption
import com.bookclub.app.core.product.clubs.ClubSummary
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.feature.reactions.ReactionsScreen
import com.bookclub.app.feature.reactions.composer.PageReactionComposerDialog
import com.bookclub.app.feature.reactions.state.ReactionsSubmissionState

/** Dialog layer of the Reactions screen. State stays in [ReactionsScreen]; this only hosts dialogs. */
@Composable
internal fun ReactionsDialogs(
    userBookId: String?,
    entry: LibraryBook?,
    pageComposer: ReactionsSubmissionState,
    pageReactionTarget: PageReactionTarget,
    reactionBookPageCount: Int,
    audienceOptions: List<ClubBookAudienceOption>,
    audienceOptionsLoading: Boolean,
    audienceOptionsLoaded: Boolean,
    audienceOptionsError: String?,
    allClubSummaries: List<ClubSummary>,
    pageReactionError: String?,
    isSavingPageReaction: Boolean,
    selectedClub: ClubBookAudienceOption?,
    clubPickerOpen: Boolean,
    audienceAnnotationID: String?,
    pageAudienceTarget: PageReactionRow?,
    deleteTarget: ReactionProjection?,
    pageDeleteTarget: PageReactionRow?,
    jumpDialogOpen: Boolean,
    jumpValue: String,
    exactPage: Int?,
    totalPages: Int,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    onClubPickerOpenChange: (Boolean) -> Unit,
    onClubSelected: (ClubBookAudienceOption) -> Unit,
    onAudienceAnnotationChange: (String?) -> Unit,
    onPageAudienceTargetChange: (PageReactionRow?) -> Unit,
    onDeleteTargetChange: (ReactionProjection?) -> Unit,
    onPageDeleteTargetChange: (PageReactionRow?) -> Unit,
    onJumpDialogOpenChange: (Boolean) -> Unit,
    onJumpValueChange: (String) -> Unit,
    onExactPageChange: (Int?) -> Unit,
) {
    if (pageComposer.open && (pageReactionTarget.isOwner || pageReactionTarget.isClub)) {
        PageReactionComposerDialog(
            pageCount = reactionBookPageCount,
            audienceOptions = audienceOptions,
            audienceOptionsLoading = audienceOptionsLoading,
            audienceOptionsLoaded = audienceOptionsLoaded,
            audienceOptionsError = audienceOptionsError,
            onRetryAudience = {
                userBookId?.let { actions.loadAnnotationAudienceOptions(it, true) }
            },
            errorMessage = pageReactionError,
            isSaving = isSavingPageReaction,
            copy = copy,
            language = language,
            onDismiss = {
                if (!isSavingPageReaction) {
                    pageComposer.observedSaving = false
                    pageComposer.open = false
                }
            },
            onPublish = { page, content, visibility, clubBookIds ->
                pageComposer.submissionStarted = true
                pageComposer.observedSaving = false
                actions.savePageReaction(
                    PageReactionCreateRequest(
                        target = pageReactionTarget,
                        bookPage = page,
                        bookPageEnd = null,
                        content = content,
                        visibility = visibility,
                        clubBookIds = clubBookIds,
                    )
                )
            },
        )
    }

    if (clubPickerOpen) {
        ReactionsClubPickerDialog(
            options = audienceOptions,
            selected = selectedClub,
            copy = copy,
            language = language,
            onDismiss = { onClubPickerOpenChange(false) },
            onSelect = { option ->
                onClubSelected(option)
            },
        )
    }

    audienceAnnotationID?.let { annotationID ->
        val annotation = entry?.noteAnnotations?.firstOrNull { it.annotationId == annotationID }
        ReactionAudienceDialog(
            annotation = annotation,
            options = audienceOptions,
            isLoading = audienceOptionsLoading,
            copy = copy,
            language = language,
            onDismiss = { onAudienceAnnotationChange(null) },
            onApply = { audience ->
                userBookId?.let { actions.updateBookNoteAudience(it, annotationID, audience) }
                onAudienceAnnotationChange(null)
            },
        )
    }

    pageAudienceTarget?.let { row ->
        PageReactionAudienceDialog(
            row = row,
            options = audienceOptions,
            allClubs = allClubSummaries,
            isLoading = audienceOptionsLoading,
            isSaving = isSavingPageReaction,
            copy = copy,
            language = language,
            onDismiss = { onPageAudienceTargetChange(null) },
            onApply = { visibility, clubBookIds ->
                userBookId?.let { userBookId ->
                    actions.updatePageReactionAudience(
                        PageReactionAudienceUpdateRequest(
                            target = PageReactionTarget(userBookId = userBookId),
                            bookPage = row.bookPage,
                            reactionId = row.reactionId,
                            visibility = visibility,
                            clubBookIds = clubBookIds,
                        )
                    )
                }
                onPageAudienceTargetChange(null)
            },
        )
    }

    deleteTarget?.let { row ->
        ReactionsDeleteDialog(
            copy = copy,
            language = language,
            onDismiss = { onDeleteTargetChange(null) },
            onConfirm = {
                if (userBookId != null) actions.deleteBookReaction(userBookId, row.annotationId)
                onDeleteTargetChange(null)
            },
        )
    }

    pageDeleteTarget?.let { row ->
        PageReactionDeleteDialog(
            isSaving = isSavingPageReaction,
            copy = copy,
            language = language,
            onDismiss = { onPageDeleteTargetChange(null) },
            onConfirm = {
                actions.deletePageReaction(
                    PageReactionMutationRequest(
                        target = pageReactionTarget,
                        bookPage = row.bookPage,
                        reactionId = row.reactionId,
                    )
                )
                onPageDeleteTargetChange(null)
            },
        )
    }

    if (jumpDialogOpen) {
        ReactionsJumpDialog(
            value = jumpValue,
            onValueChange = onJumpValueChange,
            hasExactPage = exactPage != null,
            copy = copy,
            language = language,
            onDismiss = { onJumpDialogOpenChange(false) },
            onShowAll = {
                onExactPageChange(null)
                onJumpDialogOpenChange(false)
            },
            onJump = {
                val parsed = jumpValue.toIntOrNull()
                if (parsed != null && parsed in 0..totalPages) {
                    onExactPageChange(parsed)
                    onJumpDialogOpenChange(false)
                }
            },
        )
    }
}
