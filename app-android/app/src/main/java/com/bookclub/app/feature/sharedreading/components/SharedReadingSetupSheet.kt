package com.bookclub.app.feature.sharedreading.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.feature.clubs.models.APIClubBook
import com.bookclub.app.feature.sharedreading.models.SharedReadingSetupEntryMode
import com.bookclub.app.feature.sharedreading.models.showDateTimePicker
import com.bookclub.app.feature.sharedreading.models.formatSharedDate
import com.bookclub.app.ui.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.launch

@Composable
internal fun SharedReadingSetupSheet(books: List<APIClubBook>, defaultDuration: Int,
    entryMode: SharedReadingSetupEntryMode = SharedReadingSetupEntryMode.Manual, isSubmitting: Boolean,
    onConfirm: suspend (String, Instant?, Int) -> Boolean) {
    val copy = LocalProductCopy.current.bookclubCopy(LocalAppSettings.current.language)
    val dismiss = LocalDismiss.current; val scope = LocalBookclubTaskScope.current; val context = LocalContext.current
    var selectedBookID by remember { mutableStateOf<String?>(null) }
    var isScheduling by remember { mutableStateOf(false) }
    var startsNow by remember { mutableStateOf(true) }
    var scheduledDate by remember { mutableStateOf(Instant.now().plusSeconds(3_600)) }
    val duration = remember { mutableStateOf(defaultDuration.coerceIn(1, 365)) }
    var isSaving by remember { mutableStateOf(false) }
    var didFail by remember { mutableStateOf(false) }
    val selectedBook = books.firstOrNull { it.id == selectedBookID }
    val disabled = isSaving || isSubmitting
    fun choose(id: String) { selectedBookID = id; didFail = false; isScheduling = true }
    SharedReadingSelectionSheet(copy, disabled, dismiss, if (isScheduling) ({ isScheduling = false }) else null,
        footer = if (isScheduling) ({
            BookclubButton(copy.text("sharedReadingStart"), {
                val id = selectedBookID
                if (id != null && !disabled) {
                    isSaving = true; didFail = false
                    scope.launch {
                        val succeeded = onConfirm(id, if (startsNow) null else scheduledDate, duration.value)
                        isSaving = false
                        if (succeeded) dismiss() else didFail = true
                    }
                }
            }, isLoading = disabled, enabled = selectedBook != null && !disabled)
        }) else null) {
        if (!isScheduling) {
            if (entryMode == SharedReadingSetupEntryMode.Random) SharedReadingRandomDraw(books, copy, ::choose)
            else SharedReadingManualPicker(books, selectedBookID, copy, ::choose)
        } else {
            Text(copy.text("sharedReadingSetPace"), style = BookclubThemeValues.type.headlineLarge)
            selectedBook?.let { SharedReadingBookOption(it) }
            if (didFail) BookclubNotice(copy.text("sharedReadingSelectFailed"), true)
            Text(copy.text("sharedReadingTimingSection"), style = BookclubThemeValues.type.headlineSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                FilterChip(startsNow, { if (!disabled) startsNow = true }, { Text(copy.text("sharedReadingStartNow")) }, enabled = !disabled)
                FilterChip(!startsNow, { if (!disabled) startsNow = false }, { Text(copy.text("sharedReadingSchedule")) }, enabled = !disabled)
            }
            if (!startsNow) OutlinedButton({ showDateTimePicker(context, scheduledDate.atZone(ZoneId.systemDefault())) { scheduledDate = it.toInstant() } }, enabled = !disabled) {
                Text(copy.text("sharedReadingStartsLabel") + ": " + formatSharedDate(scheduledDate.toString(), copy.language))
            }
            SharedReadingDurationPicker(duration, copy, !disabled)
        }
    }
}
