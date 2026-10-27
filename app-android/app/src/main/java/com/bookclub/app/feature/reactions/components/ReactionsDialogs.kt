package com.bookclub.app.feature.reactions.components

import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.feature.clubs.models.ClubBookAudienceOption
import com.bookclub.app.feature.clubs.models.ClubSummary
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.feature.reactions.composer.PageReactionComposerDialog
import com.bookclub.app.feature.reactions.state.ReactionsSubmissionState

/** Dialog layer of the Reactions view. State stays in the route-owned ReactionsModel. */
@Composable
internal fun ReactionsDialogs(
    userBookId: String?,
    pageComposer: ReactionsSubmissionState,
    pageReactionTarget: PageReactionTarget,
    reactionBookPageCount: Long,
    audienceOptions: List<ClubBookAudienceOption>,
    audienceOptionsLoading: Boolean,
    audienceOptionsLoaded: Boolean,
    audienceOptionsError: String?,
    allClubSummaries: List<ClubSummary>,
    pageReactionError: String?,
    isSavingPageReaction: Boolean,
    selectedClub: ClubBookAudienceOption?,
    clubPickerOpen: Boolean,
    pageAudienceTarget: PageReactionRow?,
    pageDeleteTarget: PageReactionRow?,
    jumpDialogOpen: Boolean,
    exactPage: Long?,
    totalPages: Long,
    copy: ProductCopy,
    language: ProductLanguage,
    onRetryAudience: () -> Unit,
    onPublish: (PageReactionCreateRequest) -> Unit,
    onUpdateAudience: (PageReactionAudienceUpdateRequest) -> Unit,
    onDelete: (PageReactionMutationRequest) -> Unit,
    onClubPickerOpenChange: (Boolean) -> Unit,
    onClubSelected: (ClubBookAudienceOption) -> Unit,
    onPageAudienceTargetChange: (PageReactionRow?) -> Unit,
    onPageDeleteTargetChange: (PageReactionRow?) -> Unit,
    onJumpDialogOpenChange: (Boolean) -> Unit,
    onExactPageChange: (Long?) -> Unit,
) {
    if ((pageComposer.open && (pageReactionTarget.isOwner || pageReactionTarget.isClub)) ||
        clubPickerOpen || pageAudienceTarget != null || pageDeleteTarget != null || jumpDialogOpen) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()
    }
    if (pageComposer.open && (pageReactionTarget.isOwner || pageReactionTarget.isClub)) {
        PageReactionComposerDialog(
            pageCount = reactionBookPageCount,
            audienceOptions = audienceOptions,
            audienceOptionsLoading = audienceOptionsLoading,
            audienceOptionsLoaded = audienceOptionsLoaded,
            audienceOptionsError = audienceOptionsError,
            onRetryAudience = onRetryAudience,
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
                onPublish(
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
                    onUpdateAudience(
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

    pageDeleteTarget?.let { row ->
        PageReactionDeleteDialog(
            isSaving = isSavingPageReaction,
            copy = copy,
            language = language,
            onDismiss = { onPageDeleteTargetChange(null) },
            onConfirm = {
                onDelete(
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
            totalPages = totalPages,
            initialPage = exactPage,
            copy = copy.bookclubCopy(language),
            onDismiss = { onJumpDialogOpenChange(false) },
            onShowAll = {
                onExactPageChange(null)
                onJumpDialogOpenChange(false)
            },
            onJump = { page ->
                onExactPageChange(page)
                onJumpDialogOpenChange(false)
            },
        )
    }
}
