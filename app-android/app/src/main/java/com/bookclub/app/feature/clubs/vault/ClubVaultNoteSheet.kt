package com.bookclub.app.feature.clubs.vault

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.core.product.reactions.takeCodePoints
import com.bookclub.app.core.product.userbook.AnnotationKind
import com.bookclub.app.core.product.userbook.UserBookAnnotationAudience
import com.bookclub.app.core.product.userbook.UserBookAnnotationVisibility
import com.bookclub.app.feature.clubs.detail.models.defaultClubVaultNoteAudience
import com.bookclub.app.feature.communitynotes.ShareWithCommunityToggle
import com.bookclub.app.feature.userbook.sheets.SheetColumn
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubChip
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubField
import com.bookclub.app.ui.components.BookclubNookArtBackground
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubRating
import com.bookclub.app.ui.components.BookclubSectionTitle
import com.bookclub.app.ui.components.BookclubTextButton
import com.bookclub.app.ui.components.NookSheetHandle
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubNookArtMetric
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

private enum class ClubVaultNoteAudienceMode { AllClubs, Private, PerClub }

@Composable
internal fun ClubVaultNoteSheet(
    sheet: ProductSheet.NoteEditor,
    entry: LibraryEntry,
    state: BookclubUiState,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    val isReview = sheet.kind == AnnotationKind.REVIEW
    val isEditing = sheet.editingAnnotationId != null
    val maxCodePoints = if (isReview) {
        maxOf(AnnotationKind.REVIEW_MAX_CODE_POINTS, entry.reviewAnnotation?.migratedTextLength ?: 0)
    } else {
        AnnotationKind.NOTE_MAX_CODE_POINTS
    }
    var draft by remember(sheet) { mutableStateOf(sheet.initialText) }
    var mode by remember(sheet) { mutableStateOf(ClubVaultNoteAudienceMode.AllClubs) }
    var selectedClubBookIds by remember(sheet) { mutableStateOf(setOf(sheet.clubBookId)) }
    var audienceSeeded by remember(sheet) { mutableStateOf(false) }
    var sharesWithCommunity by remember(sheet) { mutableStateOf(false) }
    var observedSaveInFlight by remember(sheet) { mutableStateOf(false) }
    var submittedText by remember(sheet) { mutableStateOf<String?>(null) }
    var confirmingDiscard by remember(sheet) { mutableStateOf(false) }
    val options = state.product.library.annotationAudienceOptions[sheet.userBookId].orEmpty()
    val audienceLoading = sheet.userBookId in state.product.library.annotationAudienceLoadingIds
    val isSaving = sheet.userBookId in state.product.library.mutatingIds
    val operationError = state.product.library.operationErrors[sheet.userBookId]
    val audience = when (mode) {
        ClubVaultNoteAudienceMode.AllClubs -> UserBookAnnotationAudience.AllClubs
        ClubVaultNoteAudienceMode.Private -> UserBookAnnotationAudience.Private
        ClubVaultNoteAudienceMode.PerClub -> selectedClubBookIds.takeIf { it.isNotEmpty() }?.let {
            UserBookAnnotationAudience.selectedClubs(it.toList())
        }
    }
    val trimmed = draft.trim()
    val canSave = trimmed.isNotEmpty() && trimmed.codePointCount(0, trimmed.length) <= maxCodePoints &&
        (!isEditing || trimmed != sheet.initialText.trim()) &&
        audience != null && !isSaving && !audienceLoading

    LaunchedEffect(options, audienceLoading, sheet.clubBookId) {
        if (!audienceSeeded && (!audienceLoading || options.any { it.clubBookId == sheet.clubBookId })) {
            val defaultAudience = defaultClubVaultNoteAudience(options, sheet.clubBookId)
            mode = if (defaultAudience.visibility == UserBookAnnotationVisibility.Club) {
                ClubVaultNoteAudienceMode.PerClub
            } else {
                ClubVaultNoteAudienceMode.AllClubs
            }
            selectedClubBookIds = defaultAudience.canonicalClubBookIds.toSet()
            audienceSeeded = true
        }
    }
    LaunchedEffect(draft) {
        actions.setNoteEditorDraftDirty(draft.isNotBlank() && draft != sheet.initialText)
    }
    LaunchedEffect(isSaving, submittedText, operationError) {
        if (isSaving) {
            observedSaveInFlight = true
        } else if (observedSaveInFlight && submittedText != null && operationError == null) {
            actions.dismissSheet()
        }
    }
    LaunchedEffect(operationError) {
        if (operationError != null) submittedText = null
    }

    fun dismissOrConfirm() {
        if (draft.isBlank() || draft == sheet.initialText) actions.dismissSheet() else confirmingDiscard = true
    }

    Box(modifier = Modifier.fillMaxWidth()) {
    if (isReview) {
        BookclubNookArtBackground(Modifier.align(Alignment.TopCenter))
        NookSheetHandle(Modifier.align(Alignment.TopCenter))
    }
    SheetColumn(topInset = if (isReview) BookclubNookArtMetric.contentTopInset else null) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            Text(
                copy.text(
                    when {
                        isEditing -> "bookEditReviewShort"
                        isReview -> "clubVaultAddReview"
                        else -> "clubVaultAddNote"
                    },
                    language,
                ),
                style = BookclubThemeValues.type.headlineMedium,
            )
        }
        BookclubCard(contentPadding = BookclubSpace.cardPadding) {
            Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm), verticalAlignment = Alignment.Top) {
                BookclubCover(entry.book.title, entry.book.normalizedCoverUrl, width = BookclubCoverMetric.smallWidth)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                    Text(entry.book.title, style = BookclubThemeValues.type.headlineSmall)
                    Text(
                        entry.book.authorLine,
                        style = BookclubThemeValues.type.bodyMedium,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                }
            }
        }
        if (isReview) {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                BookclubSectionTitle(copy.text("bookRatingTitle", language))
                BookclubRating(
                    value = entry.userBook.rating,
                    accessibilityValue = copy.text("bookRatingTitle", language),
                    onChange = if (isSaving) null else { rating -> actions.setBookRating(entry.id, rating) },
                )
            }
        }
        if (!isEditing) {
            Text(
                copy.text("bookNoteAudienceTitle", language),
                style = BookclubThemeValues.type.labelBold,
                color = BookclubThemeValues.colors.onSurface,
            )
        }
        if (!isEditing) Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        ) {
            BookclubChip(
                label = copy.text("bookNoteAudienceAllClubs", language),
                selected = mode == ClubVaultNoteAudienceMode.AllClubs,
                onClick = { mode = ClubVaultNoteAudienceMode.AllClubs },
            )
            BookclubChip(
                label = copy.text("bookNoteAudiencePrivate", language),
                selected = mode == ClubVaultNoteAudienceMode.Private,
                onClick = { mode = ClubVaultNoteAudienceMode.Private },
            )
            BookclubChip(
                label = copy.text("bookNoteAudiencePerClub", language),
                selected = mode == ClubVaultNoteAudienceMode.PerClub,
                onClick = { mode = ClubVaultNoteAudienceMode.PerClub },
            )
        }
        if (!isEditing && mode == ClubVaultNoteAudienceMode.PerClub) {
            if (audienceLoading) {
                Text(copy.text("bookNoteAudienceLoading", language), style = BookclubThemeValues.type.bodyMedium)
            } else if (options.isEmpty()) {
                BookclubNotice(copy.text("bookNoteAudienceNoClubs", language), true)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                    options.forEach { option ->
                        BookclubChip(
                            label = option.clubName,
                            selected = option.clubBookId in selectedClubBookIds,
                            onClick = {
                                selectedClubBookIds = if (option.clubBookId in selectedClubBookIds) {
                                    selectedClubBookIds - option.clubBookId
                                } else {
                                    selectedClubBookIds + option.clubBookId
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            allowsMultiline = true,
                            fillsWidth = true,
                        )
                    }
                }
            }
        }
        if (!isEditing && mode != ClubVaultNoteAudienceMode.Private) {
            ShareWithCommunityToggle(
                checked = sharesWithCommunity,
                onCheckedChange = { sharesWithCommunity = it },
                identifier = "note.share-community.draft",
                copy = copy,
                language = language,
                enabled = !isSaving,
            )
        }
        BookclubField(
            label = copy.text(if (isReview) "bookReviewLabel" else "bookNotesTitle", language),
            placeholder = copy.text(if (isReview) "bookReviewPlaceholder" else "bookNotePlaceholder", language),
            value = draft,
            onValueChange = { draft = it.takeCodePoints(maxCodePoints) },
            enabled = !isSaving,
            minLines = 4,
            maxLines = 8,
        )
        operationError?.let { BookclubNotice(it, true) }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BookclubTextButton(copy.text("bookCancel", language), ::dismissOrConfirm)
            BookclubButton(
                copy.text("bookNoteSave", language),
                onClick = {
                    val editingId = sheet.editingAnnotationId
                    if (editingId != null) {
                        submittedText = trimmed
                        actions.updateBookReviewText(sheet.userBookId, editingId, trimmed)
                    } else audience?.let {
                        submittedText = trimmed
                        val shares = sharesWithCommunity && mode != ClubVaultNoteAudienceMode.Private
                        if (isReview) {
                            actions.addBookReview(sheet.userBookId, trimmed, it, shares)
                        } else {
                            actions.setBookNotesAudience(sheet.userBookId, entry.notes + trimmed, it, shares)
                        }
                    }
                },
                enabled = canSave,
                isLoading = isSaving,
                size = BookclubButtonSize.Medium,
                fullWidth = false,
            )
        }
    }
    }

    if (confirmingDiscard) {
        AlertDialog(
            onDismissRequest = { confirmingDiscard = false },
            title = { Text(copy.text("bookNoteDiscardTitle", language)) },
            text = { Text(copy.text("bookNoteDiscardBody", language)) },
            confirmButton = {
                TextButton(onClick = { confirmingDiscard = false; actions.dismissSheet() }) {
                    Text(copy.text("bookNoteDiscard", language))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmingDiscard = false }) {
                    Text(copy.text("bookCancel", language))
                }
            },
        )
    }
}
