package com.bookclub.app.feature.userbook

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.userbook.AnnotationKind
import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.core.product.clubs.ClubBookAudienceOption
import com.bookclub.app.core.product.userbook.UserBookAnnotationAudience
import com.bookclub.app.core.product.userbook.UserBookAnnotationVisibility
import com.bookclub.app.feature.communitynotes.ShareWithCommunityToggle
import com.bookclub.app.ui.components.BookclubActionGroup
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubChip
import com.bookclub.app.ui.components.BookclubTextButton
import com.bookclub.app.ui.theme.BookclubAccent
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

internal fun perClubSelection(audience: UserBookAnnotationAudience): Set<String> =
    audience.canonicalClubBookIds.toSet().takeIf {
        audience.visibility == UserBookAnnotationVisibility.Club
    } ?: emptySet()

internal fun noteAudienceChipLabel(
    audience: UserBookAnnotationAudience,
    shared: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
): String {
    val isPrivate = audience.visibility == UserBookAnnotationVisibility.Private ||
        audience.visibility == UserBookAnnotationVisibility.Unknown
    val base = when (audience.visibility) {
        UserBookAnnotationVisibility.AllClubs -> copy.text("bookNoteAudienceAllClubs", language)
        UserBookAnnotationVisibility.Private,
        UserBookAnnotationVisibility.Unknown -> copy.text("bookNoteAudienceOnlyMe", language)
        UserBookAnnotationVisibility.Club -> if (audience.canonicalClubBookIds.size == 1) {
            copy.text("bookNoteAudienceOneClub", language)
        } else {
            copy.text(
                "bookNoteAudienceCount",
                language,
                parameters = mapOf("count" to audience.canonicalClubBookIds.size.toString()),
            )
        }
    }
    return if (shared && !isPrivate) base + copy.text("bookNoteAudienceAnonymousSuffix", language) else base
}

/** The write action first, "view more" (only when there is more) under it. */
@Composable
internal fun AnnotationFooter(
    viewMoreLabel: String?,
    viewMoreTag: String,
    onViewMore: () -> Unit,
    writeLabel: String,
    writeTag: String,
    enabled: Boolean,
    onWrite: () -> Unit,
) {
    BookclubActionGroup {
        BookclubButton(
            label = writeLabel,
            onClick = onWrite,
            modifier = Modifier.testTag(writeTag),
            variant = BookclubButtonVariant.Ghost,
            size = BookclubButtonSize.Medium,
            enabled = enabled,
        )
        if (viewMoreLabel != null) {
            BookclubButton(
                label = viewMoreLabel,
                onClick = onViewMore,
                modifier = Modifier.testTag(viewMoreTag),
                variant = BookclubButtonVariant.Text,
                size = BookclubButtonSize.Medium,
            )
        }
    }
}

internal const val NOTE_PREVIEW_LIMIT = 3

internal fun notePrivacyIcon(mode: UserBookAnnotationVisibility): androidx.compose.ui.graphics.vector.ImageVector = when (mode) {
    UserBookAnnotationVisibility.AllClubs -> Icons.Outlined.Public
    UserBookAnnotationVisibility.Private, UserBookAnnotationVisibility.Unknown -> Icons.Outlined.Lock
    UserBookAnnotationVisibility.Club -> Icons.Outlined.Groups
}

@Composable
internal fun noteAccent(audience: UserBookAnnotationAudience): BookclubAccent = when (audience.visibility) {
    UserBookAnnotationVisibility.AllClubs -> BookclubThemeValues.accents.moss
    UserBookAnnotationVisibility.Private, UserBookAnnotationVisibility.Unknown -> BookclubThemeValues.accents.cobalt
    UserBookAnnotationVisibility.Club -> BookclubThemeValues.accents.amber
}

@Composable
internal fun NoteAudienceChip(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    enabled: Boolean,
    tint: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // A quiet text control in the note's own ink: the audience is a fact about the note, so the
    // note text (not this control) carries the eye. No fill or outline.
    Row(
        modifier = modifier
            .heightIn(min = BookclubSpace.minimumTouchTarget)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { this.contentDescription = contentDescription },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(BookclubIconSize.small))
        Text(label, style = BookclubThemeValues.type.labelSmall, color = tint, modifier = Modifier.weight(1f, fill = false))
        Icon(
            Icons.Outlined.KeyboardArrowDown,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(BookclubIconSize.small),
        )
    }
}

private enum class NoteAudienceEditorMode { OnlyMe, AllClubs, PickClubs }

/** Only me / All clubs / Pick clubs, plus the dependent anonymous book-page switch (hidden for Only me). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NoteAudienceEditorDialog(
    copy: ProductCopy,
    language: ProductLanguage,
    options: List<ClubBookAudienceOption>,
    isLoading: Boolean,
    initialAudience: UserBookAnnotationAudience,
    initialShared: Boolean,
    isApplying: Boolean,
    onApply: (UserBookAnnotationAudience, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var mode by remember(initialAudience) {
        mutableStateOf(
            when (initialAudience.visibility) {
                UserBookAnnotationVisibility.AllClubs -> NoteAudienceEditorMode.AllClubs
                UserBookAnnotationVisibility.Club -> NoteAudienceEditorMode.PickClubs
                UserBookAnnotationVisibility.Private,
                UserBookAnnotationVisibility.Unknown -> NoteAudienceEditorMode.OnlyMe
            },
        )
    }
    var draftClubBookIds by remember(initialAudience) { mutableStateOf(perClubSelection(initialAudience)) }
    var draftShared by remember(initialAudience, initialShared) { mutableStateOf(initialShared) }
    val canApply = !isApplying && when (mode) {
        NoteAudienceEditorMode.PickClubs -> draftClubBookIds.isNotEmpty()
        else -> true
    }

    AlertDialog(
        onDismissRequest = { if (!isApplying) onDismiss() },
        title = { Text(copy.text("bookNoteAudienceTitle", language)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth().testTag("note.audience.mode"),
                    horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                    verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                ) {
                    BookclubChip(
                        label = copy.text("bookNoteAudienceOnlyMe", language),
                        selected = mode == NoteAudienceEditorMode.OnlyMe,
                        onClick = { mode = NoteAudienceEditorMode.OnlyMe },
                    )
                    BookclubChip(
                        label = copy.text("bookNoteAudienceAllClubs", language),
                        selected = mode == NoteAudienceEditorMode.AllClubs,
                        onClick = { mode = NoteAudienceEditorMode.AllClubs },
                    )
                    BookclubChip(
                        label = copy.text("bookNoteAudienceMyClubs", language),
                        selected = mode == NoteAudienceEditorMode.PickClubs,
                        onClick = { mode = NoteAudienceEditorMode.PickClubs },
                    )
                }
                if (mode == NoteAudienceEditorMode.PickClubs) {
                    if (isLoading) {
                        Text(copy.text("bookNoteAudienceLoading", language))
                    } else if (options.isEmpty()) {
                        Text(
                            copy.text("bookNoteAudienceNoClubs", language),
                            color = BookclubThemeValues.colors.onSurfaceVariant,
                        )
                    } else {
                        BookclubTextButton(
                            label = copy.text("bookNoteAudienceSelectAll", language),
                            onClick = { draftClubBookIds = options.map { it.clubBookId }.toSet() },
                            enabled = draftClubBookIds.size < options.size && !isApplying,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        options.forEach { option ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = BookclubSpace.minimumTouchTarget)
                                    .clickable(enabled = !isApplying) {
                                        val next = draftClubBookIds.toMutableSet()
                                        if (option.clubBookId in next) next.remove(option.clubBookId) else next.add(option.clubBookId)
                                        draftClubBookIds = next
                                    }
                                    .padding(vertical = BookclubSpace.micro),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                            ) {
                                Text(
                                    option.clubName,
                                    modifier = Modifier.weight(1f),
                                    style = BookclubThemeValues.type.bodyMedium,
                                )
                                Switch(
                                    checked = option.clubBookId in draftClubBookIds,
                                    onCheckedChange = null,
                                    enabled = !isApplying,
                                )
                            }
                        }
                    }
                }
                if (mode != NoteAudienceEditorMode.OnlyMe) {
                    ShareWithCommunityToggle(
                        checked = draftShared,
                        onCheckedChange = { draftShared = it },
                        identifier = "note.share-community.editor",
                        copy = copy,
                        language = language,
                        enabled = !isApplying,
                    )
                }
            }
        },
        confirmButton = {
            BookclubTextButton(
                label = copy.text("bookNoteAudienceDone", language),
                onClick = {
                    val audience = when (mode) {
                        NoteAudienceEditorMode.OnlyMe -> UserBookAnnotationAudience.Private
                        NoteAudienceEditorMode.AllClubs -> UserBookAnnotationAudience.AllClubs
                        NoteAudienceEditorMode.PickClubs -> UserBookAnnotationAudience.selectedClubs(draftClubBookIds.toList())
                    }
                    onApply(audience, mode != NoteAudienceEditorMode.OnlyMe && draftShared)
                },
                enabled = canApply,
            )
        },
        dismissButton = {
            BookclubTextButton(
                label = copy.text("bookCancel", language),
                onClick = onDismiss,
                enabled = !isApplying,
            )
        },
    )
}

/** Full-width Note | Review selector shared by the section and the composer. */
@Composable
internal fun AnnotationKindTabs(
    selected: String,
    onSelect: (String) -> Unit,
    noteLabel: String,
    reviewLabel: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
    ) {
        BookclubChip(
            label = noteLabel,
            selected = selected == AnnotationKind.NOTE,
            onClick = { onSelect(AnnotationKind.NOTE) },
            modifier = Modifier.weight(1f),
            fillsWidth = true,
        )
        BookclubChip(
            label = reviewLabel,
            selected = selected == AnnotationKind.REVIEW,
            onClick = { onSelect(AnnotationKind.REVIEW) },
            modifier = Modifier.weight(1f),
            fillsWidth = true,
        )
    }
}
