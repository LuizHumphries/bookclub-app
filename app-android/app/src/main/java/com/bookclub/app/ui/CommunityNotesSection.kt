package com.bookclub.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.CommunityNotesPhase
import com.bookclub.app.app.CommunityNotesUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.CommunityNote
import com.bookclub.app.core.product.SafetyReportTarget
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubNoticeLeading
import com.bookclub.app.ui.components.BookclubNoticeTone
import com.bookclub.app.ui.components.BookclubSectionTitle
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

private const val COMMUNITY_NOTES_PREVIEW = 3

/**
 * Anonymous, paginated "Notes from readers" for one book. Draws no author, avatar or
 * club: the API sends none and a note must stay anonymous. Reloads from page one each
 * time it enters composition.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun CommunityNotesSection(
    bookId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
    allowsReport: Boolean = true,
) {
    val language = state.language
    val notes = state.product.communityNotes[bookId] ?: CommunityNotesUiState()
    var isShowingAll by remember(bookId) { mutableStateOf(false) }
    LaunchedEffect(bookId) { actions.loadCommunityNotes(bookId) }

    Column(
        modifier = Modifier.fillMaxWidth().testTag("community-notes"),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
    ) {
        BookclubSectionTitle(copy.text("communityNotesTitle", language))
        Text(
            copy.text("communityNotesIntro", language),
            style = BookclubThemeValues.type.labelSmall,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        when (notes.phase) {
            CommunityNotesPhase.Idle, CommunityNotesPhase.Loading -> BookclubNotice(
                text = copy.text("communityNotesLoading", language),
                tone = BookclubNoticeTone.Info,
                modifier = Modifier.testTag("community-notes.loading"),
                leading = BookclubNoticeLeading.Progress,
            )
            CommunityNotesPhase.NotFound -> BookclubNotice(
                text = copy.text("communityNotesNotFound", language),
                isError = false,
                modifier = Modifier.testTag("community-notes.not-found"),
            )
            CommunityNotesPhase.Failed -> Column(
                modifier = Modifier.testTag("community-notes.error"),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
            ) {
                BookclubNotice(copy.text("communityNotesError", language), isError = true)
                BookclubButton(
                    label = copy.text("communityNotesRetry", language),
                    onClick = { actions.loadCommunityNotes(bookId) },
                    modifier = Modifier.testTag("community-notes.retry"),
                    variant = BookclubButtonVariant.Tonal,
                    size = BookclubButtonSize.Medium,
                    fullWidth = false,
                )
            }
            CommunityNotesPhase.Loaded -> {
                if (notes.notes.isEmpty()) {
                    Text(
                        copy.text("communityNotesEmpty", language),
                        modifier = Modifier.testTag("community-notes.empty"),
                        style = BookclubThemeValues.type.bodyMedium,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                } else {
                    notes.notes.take(COMMUNITY_NOTES_PREVIEW).forEach { note ->
                        CommunityNoteRow(bookId, note, copy, language, actions, allowsReport)
                    }
                    if (notes.notes.size > COMMUNITY_NOTES_PREVIEW || notes.hasNextPage || (notes.total ?: 0L) > COMMUNITY_NOTES_PREVIEW) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = BookclubSpace.minimumTouchTarget)
                                .testTag("community-notes.see-more")
                                .clickable(role = Role.Button) {
                                    actions.resetCommunityNotesSheet(bookId)
                                    actions.loadCommunityNotesPage(bookId, 1)
                                    isShowingAll = true
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                copy.text("communityNotesSeeMore", language),
                                modifier = Modifier.weight(1f),
                                style = BookclubThemeValues.type.labelBold,
                                color = BookclubThemeValues.colors.onSurface,
                            )
                            Icon(
                                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = null,
                                tint = BookclubThemeValues.colors.onSurfaceVariant,
                                modifier = Modifier.size(BookclubIconSize.medium),
                            )
                        }
                    }
                    if (isShowingAll) {
                        ModalBottomSheet(
                            onDismissRequest = { isShowingAll = false },
                            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                            modifier = Modifier.semantics { testTagsAsResourceId = true }.testTag("community-notes.sheet"),
                        ) {
                            val sheetScroll = rememberScrollState()
                            // A new page starts at its first note, not where the Next button was.
                            LaunchedEffect(notes.sheetPage) { sheetScroll.scrollTo(0) }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(sheetScroll)
                                    .padding(horizontal = BookclubSpace.containerMargin)
                                    .padding(bottom = BookclubSpace.containerMargin),
                                verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                            ) {
                                Text(
                                    copy.text("communityNotesTitle", language),
                                    modifier = Modifier.semantics { heading() },
                                    style = BookclubThemeValues.type.headlineSmall,
                                )
                                notes.sheetNotes.forEach { note ->
                                    CommunityNoteRow(bookId, note, copy, language, actions, allowsReport)
                                }
                                if (notes.sheetFailed) {
                                    BookclubNotice(copy.text("communityNotesError", language), isError = true)
                                }
                                if (notes.sheetPageCount > 1) {
                                    // The page label sits above the buttons so large font scales and longer
                                    // Portuguese labels never squeeze it.
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                                    ) {
                                        Text(
                                            copy.text(
                                                "homePageOf",
                                                language,
                                                parameters = mapOf(
                                                    "page" to notes.sheetPage.toString(),
                                                    "total" to notes.sheetPageCount.toString(),
                                                ),
                                            ),
                                            modifier = Modifier.fillMaxWidth().testTag("community-notes.page"),
                                            style = BookclubThemeValues.type.labelBold,
                                            color = BookclubThemeValues.colors.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                                            BookclubButton(
                                                label = copy.text("communityNotesPreviousPage", language),
                                                onClick = { actions.loadCommunityNotesPage(bookId, notes.sheetPage - 1) },
                                                modifier = Modifier.weight(1f).testTag("community-notes.previous"),
                                                variant = BookclubButtonVariant.Tonal,
                                                size = BookclubButtonSize.Medium,
                                                enabled = notes.sheetPage > 1 && !notes.isLoadingSheet,
                                            )
                                            BookclubButton(
                                                label = copy.text("communityNotesNextPage", language),
                                                onClick = { actions.loadCommunityNotesPage(bookId, notes.sheetPage + 1) },
                                                modifier = Modifier.weight(1f).testTag("community-notes.next"),
                                                variant = BookclubButtonVariant.Tonal,
                                                size = BookclubButtonSize.Medium,
                                                enabled = notes.sheetPage < notes.sheetPageCount && !notes.isLoadingSheet,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CommunityNoteRow(
    bookId: String,
    note: CommunityNote,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    allowsReport: Boolean,
) {
    val text = note.text?.takeUnless { note.restricted }
    // Colour comes from the note itself (stable per id), never from who wrote it.
    val accent = BookclubThemeValues.accents.forKey(note.noteId)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(BookclubRadius.card))
            .background(if (text == null) BookclubThemeValues.colors.surfaceContainerLow else accent.messageFill)
            .padding(BookclubSpace.s2),
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        verticalAlignment = Alignment.Top,
    ) {
        // A reader's voice: a quote mark gives the note life without naming anyone.
        if (text != null) {
            Icon(
                imageVector = Icons.Outlined.FormatQuote,
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.medium),
                tint = accent.ink,
            )
        }
        if (text == null) {
            Text(
                copy.text("communityNotesRestricted", language),
                modifier = Modifier.weight(1f).testTag("community-note.restricted.${note.noteId}"),
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        } else {
            Text(
                text,
                modifier = Modifier.weight(1f).testTag("community-note.${note.noteId}"),
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurface,
            )
            if (allowsReport) {
            val reportLabel = copy.text("safetyReportAction", language)
            Box(
                modifier = Modifier
                    .size(BookclubSpace.minimumTouchTarget)
                    .testTag("community-note.report.${note.noteId}")
                    .bookclubPress(
                        onClickLabel = copy.text("communityNotesReportHint", language),
                        shape = RoundedCornerShape(BookclubRadius.pill),
                    ) { actions.reportSafetyConcern(SafetyReportTarget.CommunityNote(bookId, note.noteId)) }
                    .semantics { contentDescription = reportLabel },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Flag,
                    contentDescription = null,
                    modifier = Modifier.size(BookclubIconSize.medium),
                    tint = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
            }
        }
    }
}

/**
 * Plain switch, off by default. The help line says what it does and that it can be turned
 * off again; turning it off is the whole of the undo.
 */
@Composable
fun ShareWithCommunityToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    identifier: String,
    copy: ProductCopy,
    language: ProductLanguage,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = BookclubSpace.minimumTouchTarget)
                .testTag(identifier)
                .toggleable(
                    value = checked,
                    enabled = enabled,
                    role = Role.Switch,
                    onValueChange = onCheckedChange,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        ) {
            Text(
                copy.text("shareWithCommunityLabel", language),
                modifier = Modifier.weight(1f),
                style = BookclubThemeValues.type.labelBold,
            )
            Switch(checked = checked, onCheckedChange = null, enabled = enabled)
        }
        Text(
            copy.text("shareWithCommunityHelp", language),
            style = BookclubThemeValues.type.labelSmall,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
    }
}
