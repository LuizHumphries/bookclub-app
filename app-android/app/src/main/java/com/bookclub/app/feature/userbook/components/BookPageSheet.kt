package com.bookclub.app.feature.userbook.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.userbook.models.bookPageJumpOffsets
import com.bookclub.app.feature.userbook.models.pageAfterJump
import com.bookclub.app.ui.LocalProductCopy
import com.bookclub.app.ui.LocalBookclubTaskScope
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubPartialDatePicker
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

/** Page editor leaf. The owner supplies the save boundary and dismisses only after acceptance. */
@Composable
internal fun BookPageSheet(
    entry: LibraryBook,
    copy: BookclubCopy,
    onSave: suspend (page: Long, finish: Boolean, readAt: PartialDate?) -> Boolean,
) {
    val language = copy.language
    val scope = LocalBookclubTaskScope.current
    val maximum = entry.pageCount.coerceAtLeast(1L)
    val page = remember(entry.id, entry.currentPage) { mutableStateOf(entry.currentPage.coerceIn(0L, maximum)) }
    val current = page.value.coerceIn(0L, maximum)
    var readAt by remember(entry.id) { mutableStateOf<PartialDate?>(PartialDate.today()) }
    var isSaving by remember(entry.id) { mutableStateOf(false) }

    fun save(target: Long, finishing: Boolean) {
        if (isSaving) return
        isSaving = true
        val selectedReadAt = readAt
        scope.launch {
            try {
                onSave(target, finishing, selectedReadAt)
            } catch (error: CancellationException) {
                throw error
            } finally {
                isSaving = false
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
        Column {
            Text(
                copy.text(if (entry.record == null) "bookStartPrompt" else "bookUpdatePrompt"),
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
                label = copy.text("bookFinishAction"),
                onClick = { save(entry.pageCount, finishing = true) },
                variant = BookclubButtonVariant.Text,
                size = BookclubButtonSize.Small,
                fullWidth = false,
                enabled = !entry.isFinished && !isSaving,
                modifier = Modifier.heightIn(min = BookclubSpace.tapTarget),
            )
        }
        Slider(
            value = current.toFloat(),
            onValueChange = { page.value = it.roundToLong().coerceIn(0L, maximum) },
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
                    onClick = { page.value = pageAfterJump(current, jump, maximum) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = BookclubSpace.tapTarget),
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
            title = copy.text("bookPageReadDateLabel"),
            unknownLabel = copy.text("partialDateReadingDateUnknown"),
            copy = LocalProductCopy.current,
            language = language,
            identifier = "reading.progress.read-date",
            value = readAt,
            onValueChange = { readAt = it },
            enabled = !isSaving,
        )
        BookclubButton(
            copy.text("bookSavePage"),
            onClick = {
                save(current, finishing = !entry.isFinished && current >= entry.pageCount)
            },
            modifier = Modifier.testTag("reading.progress.save"),
            enabled = !isSaving,
            isLoading = isSaving,
        )
    }
}
