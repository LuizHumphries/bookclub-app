package com.bookclub.app.feature.userbook

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.product.userbook.AnnotationKind
import com.bookclub.app.core.product.userbook.BookNoteDeletion
import com.bookclub.app.core.product.userbook.ReadingStatus
import com.bookclub.app.core.product.userbook.UserBookAnnotationAudience
import com.bookclub.app.feature.clubs.models.displayName
import com.bookclub.app.ui.ProgressHistorySection
import com.bookclub.app.ui.components.BookclubBackHeader
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubClubTape
import com.bookclub.app.ui.components.BookclubCommunityRating
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.PageBackdrop

@Composable
fun PersonalBookScreen(
    userBookId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val entry = state.product.library.entries.firstOrNull { it.id == userBookId }
    if (entry == null) {
        PersonalBookMissing(state, copy, language, actions)
        return
    }
    val isWorking = userBookId in state.product.library.mutatingIds
    val hasPendingCompletionCorrection = userBookId in state.product.library.pendingCompletionCorrectionIds
    val menuActions = bookMenuActions(entry, hasPendingCompletionCorrection)
    var menuOpen by remember(userBookId) { mutableStateOf(false) }
    var isComposingNote by remember(userBookId) { mutableStateOf(false) }
    var correctConfirmation by remember(userBookId) { mutableStateOf(false) }
    var draftNote by remember(userBookId) { mutableStateOf("") }
    var draftKind by remember(userBookId) { mutableStateOf(AnnotationKind.NOTE) }
    var annotationTab by remember(userBookId) { mutableStateOf(AnnotationKind.NOTE) }
    var noteToDelete by remember(userBookId) { mutableStateOf<BookNoteDeletion?>(null) }
    var notesAfterAdding by remember(userBookId) { mutableStateOf<List<String>?>(null) }
    val audienceDialog = remember(userBookId) { PersonalBookAudienceDialogState() }
    var draftSharesWithCommunity by remember(userBookId) { mutableStateOf(false) }
    var allNotesOpen by remember(userBookId) { mutableStateOf(false) }
    var reviewOpen by remember(userBookId) { mutableStateOf(false) }
    val connectedClub = connectedClub(entry, state)
    val audienceOptions = state.product.library.annotationAudienceOptions[userBookId].orEmpty()
    val audienceLoading = userBookId in state.product.library.annotationAudienceLoadingIds
    val audienceDialogError = state.product.library.operationErrors[entry.id]

    PersonalBookAudienceDialogEffect(audienceDialog, isWorking, audienceDialogError)

    LaunchedEffect(entry.notes) {
        val expected = notesAfterAdding
        if (expected != null && entry.notes.size == expected.size &&
            entry.notes.groupingBy { it }.eachCount() == expected.groupingBy { it }.eachCount()
        ) {
            draftNote = ""
            draftSharesWithCommunity = false
            isComposingNote = false
            notesAfterAdding = null
        }
    }

    LaunchedEffect(entry.reviewAnnotation?.annotationId) {
        if (entry.reviewAnnotation != null && isComposingNote && draftKind == AnnotationKind.REVIEW) {
            draftNote = ""
            draftKind = AnnotationKind.NOTE
            draftSharesWithCommunity = false
            isComposingNote = false
        }
    }

    val openAudienceDialog: (String?, UserBookAnnotationAudience, Boolean) -> Unit =
        { annotationId, initialAudience, initialShared ->
            audienceDialog.open(annotationId, initialAudience, initialShared, actions, entry.id)
        }
    val requestDelete: (BookNoteDeletion) -> Unit = { noteToDelete = it }

    BookclubPage(
        flow = BookclubPageFlow.Page,
        backdrop = PageBackdrop.None,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            connectedClub?.let { club ->
                val displayName = club.displayName(copy, language)
                BookclubClubTape(
                    clubName = displayName,
                    active = entry.status == ReadingStatus.Reading,
                    accessibilityLabel = copy.text(
                        "bookReadingWithClubAccessibility",
                        language,
                        parameters = mapOf("clubName" to displayName),
                    ),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                BookclubBackHeader(
                    label = copy.text("backAction", language),
                    onBack = actions.closeDetail,
                    trailing = {
                        PersonalBookMenu(
                            entry = entry,
                            menuActions = menuActions,
                            isWorking = isWorking,
                            expanded = menuOpen,
                            copy = copy,
                            language = language,
                            actions = actions,
                            onExpandedChange = { menuOpen = it },
                            onCorrect = { correctConfirmation = true },
                        )
                    },
                )

                PersonalBookSummary(entry, copy, language, actions)
            }
        }

        if (entry.isFinished) {
            FinishedPanel(
                entry = entry,
                copy = copy,
                language = language,
                isWorking = isWorking,
                actions = actions,
                onCorrect = { correctConfirmation = true },
                onDeletePending = {
                    entry.currentRecord?.let { record ->
                        actions.showSheet(ProductSheet.DeleteReading(entry.id, record.id))
                    }
                },
            )
        } else {
            PersonalBookProgressCard(entry, isWorking, copy, language, actions)
        }

        if (entry.previousReadings.isNotEmpty()) {
            PersonalBookHistorySection(entry, copy, language, actions)
        }

        PersonalBookRatingSection(entry, isWorking, copy, language, actions)

        entry.book.communityRating?.let { BookclubCommunityRating(it, copy, language) }

        PersonalBookNotesSection(
            entry = entry,
            userBookId = userBookId,
            selectedTab = annotationTab,
            isWorking = isWorking,
            copy = copy,
            language = language,
            actions = actions,
            onTabChange = { annotationTab = it },
            onOpenAudience = openAudienceDialog,
            onDelete = requestDelete,
            onCompose = { kind ->
                draftKind = kind
                isComposingNote = true
            },
            onViewAllNotes = { allNotesOpen = true },
            onViewReview = { reviewOpen = true },
        )

        PersonalBookReactionsLink(entry.id, copy, language, actions)

        entry.currentRecord?.let { record ->
            ProgressHistorySection(
                recordId = record.id,
                refreshToken = record.updatedAt,
                copy = copy,
                language = language,
                actions = actions,
            )
        }

        state.product.library.operationErrors[entry.id]?.let { BookclubNotice(it, true) }
        entry.reviewAnnotation?.takeIf { userBookId in state.product.library.reviewConflictIds }?.let { review ->
            BookclubButton(
                label = copy.text("bookReviewEdit", language),
                onClick = {
                    openAudienceDialog(
                        review.annotationId,
                        review.audience ?: UserBookAnnotationAudience.Private,
                        review.sharedWithCommunity,
                    )
                },
                modifier = Modifier.testTag("review.edit"),
                variant = BookclubButtonVariant.Ghost,
                size = BookclubButtonSize.Medium,
            )
        }
    }

    if (isComposingNote) {
        PersonalBookNoteComposerSheet(
            entry = entry,
            draftNote = draftNote,
            draftKind = draftKind,
            draftSharesWithCommunity = draftSharesWithCommunity,
            isWorking = isWorking,
            copy = copy,
            language = language,
            onDismiss = { isComposingNote = false },
            onDraftNoteChange = { draftNote = it },
            onDraftKindChange = { draftKind = it },
            onDraftSharesChange = { draftSharesWithCommunity = it },
            onSave = { note, isReviewDraft ->
                // New notes start visible to all the reader's clubs; the switch only
                // decides whether the same note is also shown, anonymously, on the book page.
                if (isReviewDraft) {
                    actions.addBookReview(
                        entry.id,
                        note,
                        UserBookAnnotationAudience.AllClubs,
                        draftSharesWithCommunity,
                    )
                } else {
                    val updatedNotes = entry.notes + note
                    notesAfterAdding = updatedNotes
                    actions.setBookNotesAudience(
                        entry.id,
                        updatedNotes,
                        UserBookAnnotationAudience.AllClubs,
                        draftSharesWithCommunity,
                    )
                }
            },
        )
    }

    if (allNotesOpen) {
        PersonalBookAllNotesSheet(
            entry = entry,
            isWorking = isWorking,
            copy = copy,
            language = language,
            onDismiss = { allNotesOpen = false },
            onWrite = {
                allNotesOpen = false
                draftKind = AnnotationKind.NOTE
                isComposingNote = true
            },
            onOpenAudience = openAudienceDialog,
            onDelete = requestDelete,
        )
    }

    if (reviewOpen) {
        PersonalBookReviewSheet(
            entry = entry,
            isWorking = isWorking,
            copy = copy,
            language = language,
            onDismiss = { reviewOpen = false },
            onOpenAudience = openAudienceDialog,
            onDelete = requestDelete,
        )
    }

    if (audienceDialog.open) {
        PersonalBookAudienceDialog(
            dialog = audienceDialog,
            userBookId = entry.id,
            options = audienceOptions,
            isLoading = audienceLoading,
            isWorking = isWorking,
            copy = copy,
            language = language,
            actions = actions,
        )
    }

    noteToDelete?.let { deletion ->
        PersonalBookDeleteNoteDialog(
            isWorking = isWorking,
            copy = copy,
            language = language,
            onDismiss = { noteToDelete = null },
            onConfirm = {
                noteToDelete = null
                actions.deleteBookNote(entry.id, deletion)
            },
        )
    }

    if (correctConfirmation) {
        PersonalBookCorrectCompletionDialog(
            copy = copy,
            language = language,
            onDismiss = { correctConfirmation = false },
            onConfirm = {
                correctConfirmation = false
                actions.correctCompletion(entry.id)
            },
        )
    }
}
