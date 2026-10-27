package com.bookclub.app.feature.readinggoal.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardType
import com.bookclub.app.core.copy.*
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubField
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReadingGoalEditorSheet(
    year: Int,
    initialTarget: Int?,
    isSaving: Boolean,
    saveFailed: Boolean,
    copy: BookclubCopy,
    onSave: (Int) -> Unit,
    onRemove: () -> Unit,
    onCancel: () -> Unit,
) {
    var text by remember { mutableStateOf(initialTarget?.toString().orEmpty()) }
    val value = text.trim().toIntOrNull()?.takeIf { it in 1..500 }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onCancel,
        sheetState = sheetState,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
    ) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = BookclubSpace.pageHorizontalInset)
                .padding(top = BookclubSpace.stackLg, bottom = BookclubSpace.stackMd),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.inlineIconLabel)) {
                Text(copy.readingGoalEditorTitle(year), style = BookclubThemeValues.type.headlineSmall, color = BookclubThemeValues.colors.onSurface)
                Text(copy.readingGoalEditorHint(year), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                Column(Modifier.weight(1f)) {
                    BookclubField(
                        label = copy.readingGoalBooksField(),
                        value = text,
                        onValueChange = { new -> text = new },
                        modifier = Modifier.testTag("reading-goal.editor.field"),
                        placeholder = "12",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                }
                IconButton(onClick = { text = ((value ?: (initialTarget ?: 12).coerceAtMost(500)) - 1).coerceAtLeast(1).toString() }, enabled = (value ?: (initialTarget ?: 12).coerceAtMost(500)) > 1, modifier = Modifier.size(BookclubSpace.tapTarget)) {
                    Icon(Icons.Outlined.Remove, contentDescription = copy.readingGoalBooksField())
                }
                IconButton(onClick = { text = ((value ?: (initialTarget ?: 12).coerceAtMost(500)) + 1).coerceAtMost(500).toString() }, enabled = (value ?: (initialTarget ?: 12).coerceAtMost(500)) < 500, modifier = Modifier.size(BookclubSpace.tapTarget)) {
                    Icon(Icons.Outlined.Add, contentDescription = copy.readingGoalBooksField())
                }
            }
            if (saveFailed) BookclubNotice(copy.readingGoalSaveFailed(), true)
            BookclubButton(
                label = copy.readingGoalSaveAction(),
                onClick = { value?.let(onSave) },
                modifier = Modifier.testTag("reading-goal.editor.save"),
                size = BookclubButtonSize.Medium,
                enabled = value != null && !isSaving,
            )
            if (initialTarget != null) BookclubButton(
                label = copy.readingGoalRemoveAction(),
                onClick = onRemove,
                modifier = Modifier.testTag("reading-goal.editor.remove"),
                size = BookclubButtonSize.Medium,
                variant = BookclubButtonVariant.Danger,
                enabled = !isSaving,
            )
            BookclubButton(
                label = copy.text("cancelAction"),
                onClick = onCancel,
                size = BookclubButtonSize.Medium,
                variant = BookclubButtonVariant.Text,
            )
        }
    }
}
