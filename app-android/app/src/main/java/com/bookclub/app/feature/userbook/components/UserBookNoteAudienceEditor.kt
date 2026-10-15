package com.bookclub.app.feature.userbook.components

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.core.product.clubs.ClubBookAudienceOption
import com.bookclub.app.core.product.userbook.UserBookAnnotationAudience
import com.bookclub.app.core.product.userbook.UserBookAnnotationVisibility
import com.bookclub.app.feature.communitynotes.ShareWithCommunityToggle
import com.bookclub.app.feature.userbook.models.perClubSelection
import com.bookclub.app.ui.components.BookclubChip
import com.bookclub.app.ui.components.BookclubTextButton
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
private enum class NoteAudienceEditorMode { OnlyMe, AllClubs, PickClubs }

/** Only me / All clubs / Pick clubs, plus the dependent anonymous book-page switch (hidden for Only me). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun UserBookNoteAudienceEditor(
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
