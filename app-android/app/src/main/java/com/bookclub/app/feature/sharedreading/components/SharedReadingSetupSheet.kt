package com.bookclub.app.feature.sharedreading.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubBook
import com.bookclub.app.feature.sharedreading.models.formatSharedDate
import com.bookclub.app.feature.sharedreading.models.showDateTimePicker
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import java.time.ZonedDateTime

@Composable
internal fun SharedReadingSetupSheet(
    books: List<ClubBook>,
    defaultDuration: Int,
    isMutating: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    initialRandomSelection: Boolean = false,
    error: String? = null,
    onConfirm: (ClubBook, String?, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var selectedBook by remember { mutableStateOf<ClubBook?>(null) }
    var isScheduling by remember { mutableStateOf(false) }
    var startsNow by remember { mutableStateOf(true) }
    var scheduledStart by remember { mutableStateOf(ZonedDateTime.now().plusHours(1)) }
    var duration by remember { mutableStateOf(defaultDuration.coerceIn(1, 365)) }

    SharedReadingSelectionSheet(
        copy = copy, language = language, isMutating = isMutating, onDismiss = onDismiss,
        onBack = if (isScheduling) ({ isScheduling = false }) else null,
        footer = if (isScheduling) ({
            BookclubButton(
                copy.text("sharedReadingStart", language),
                enabled = selectedBook != null && !isMutating,
                isLoading = isMutating,
                onClick = {
                    selectedBook?.let { onConfirm(it, if (startsNow) null else scheduledStart.toInstant().toString(), duration) }
                },
            )
        }) else null,
    ) {
        if (isScheduling) {
            Text(copy.text("sharedReadingSetPace", language), style = BookclubThemeValues.type.headlineLarge, modifier = Modifier.semantics { heading() })
            selectedBook?.let { SharedReadingBookOption(it) }
            if (error != null) BookclubNotice(error, true)
            Text(copy.text("sharedReadingTimingSection", language), style = BookclubThemeValues.type.headlineSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                BookclubButton(
                    copy.text("sharedReadingStartNow", language), onClick = { startsNow = true },
                    variant = if (startsNow) BookclubButtonVariant.Tonal else BookclubButtonVariant.Text,
                    modifier = Modifier.weight(1f), enabled = !isMutating,
                )
                BookclubButton(
                    copy.text("sharedReadingSchedule", language), onClick = { startsNow = false },
                    variant = if (!startsNow) BookclubButtonVariant.Tonal else BookclubButtonVariant.Text,
                    modifier = Modifier.weight(1f), enabled = !isMutating,
                )
            }
            if (!startsNow) {
                BookclubButton(
                    copy.text("sharedReadingScheduledFor", language, parameters = mapOf("date" to formatSharedDate(scheduledStart.toInstant().toString(), language))),
                    onClick = { showDateTimePicker(context, scheduledStart) { scheduledStart = it } },
                    variant = BookclubButtonVariant.Tonal, enabled = !isMutating,
                )
            }
            SharedReadingDurationPicker(duration, copy, language, enabled = !isMutating) { duration = it }
        } else if (initialRandomSelection) {
            SharedReadingRandomDraw(books, copy, language, previousWinner = selectedBook) { book -> selectedBook = book; isScheduling = true }
        } else {
            SharedReadingManualPicker(books, selectedBook?.id, copy, language) { book -> selectedBook = book; isScheduling = true }
        }
    }
}
