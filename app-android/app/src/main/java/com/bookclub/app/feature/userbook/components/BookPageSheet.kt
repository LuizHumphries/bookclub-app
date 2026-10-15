package com.bookclub.app.feature.userbook.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.feature.userbook.models.bookPageJumpOffsets
import com.bookclub.app.feature.userbook.models.pageAfterJump
import com.bookclub.app.feature.userbook.sheets.SheetColumn
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubPartialDatePicker
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import kotlin.math.roundToInt
@Composable
internal fun BookPageSheet(
    entry: LibraryEntry,
    state: BookclubUiState,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    val maximum = entry.pageCount.coerceAtLeast(1)
    var page by remember(entry.id, entry.currentPage) { mutableFloatStateOf(entry.currentPage.toFloat()) }
    val current = page.roundToInt().coerceIn(0, maximum)
    val isSaving = entry.id in state.product.library.mutatingIds
    var readAt by remember(entry.id) { mutableStateOf<PartialDate?>(PartialDate.today()) }
    SheetColumn {
        Column {
            Text(
                copy.text(if (entry.currentRecord == null) "bookStartPrompt" else "bookUpdatePrompt", language),
                style = BookclubThemeValues.type.headlineSmall,
            )
            Text(
                entry.book.title,
                style = BookclubThemeValues.type.labelSmall,
                color = BookclubThemeValues.colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(current.toString(), modifier = Modifier.testTag("reading.progress.value"), style = BookclubThemeValues.type.displayLarge)
            Text("/ ${entry.pageCount}", style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            BookclubButton(
                label = copy.text("bookFinishAction", language),
                onClick = { actions.updateBookPage(entry.id, entry.pageCount, true, readAt) },
                variant = BookclubButtonVariant.Text,
                size = BookclubButtonSize.Small,
                fullWidth = false,
                enabled = !entry.isFinished && !isSaving,
                modifier = Modifier.heightIn(min = BookclubSpace.minimumTouchTarget),
            )
        }
        Slider(
            value = page,
            onValueChange = { page = it },
            valueRange = 0f..maximum.toFloat(),
            enabled = !isSaving,
            colors = SliderDefaults.colors(
                thumbColor = BookclubThemeValues.colors.tertiary,
                activeTrackColor = BookclubThemeValues.colors.tertiary,
                inactiveTrackColor = BookclubThemeValues.colors.tertiaryTint16,
            ),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.pageJumpGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            bookPageJumpOffsets.forEach { jump ->
                BookclubButton(
                    label = if (jump > 0) "+$jump" else jump.toString(),
                    onClick = { page = pageAfterJump(current, jump, maximum).toFloat() },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = BookclubSpace.minimumTouchTarget),
                    variant = BookclubButtonVariant.Ghost,
                    size = BookclubButtonSize.Small,
                    fullWidth = true,
                    enabled = !isSaving,
                    accent = if (jump > 0) {
                        BookclubThemeValues.colors.tertiary
                    } else {
                        BookclubThemeValues.colors.error
                    },
                )
            }
        }
        BookclubPartialDatePicker(
            title = copy.text("bookPageReadDateLabel", language),
            unknownLabel = copy.text("partialDateReadingDateUnknown", language),
            copy = copy,
            language = language,
            identifier = "reading.progress.read-date",
            value = readAt,
            onValueChange = { readAt = it },
            enabled = !isSaving,
        )
        BookclubButton(
            copy.text("bookSavePage", language),
            onClick = { actions.updateBookPage(entry.id, current, !entry.isFinished && current >= entry.pageCount, readAt) },
            modifier = Modifier.testTag("reading.progress.save"),
            enabled = !isSaving,
            isLoading = isSaving,
        )
    }
}
