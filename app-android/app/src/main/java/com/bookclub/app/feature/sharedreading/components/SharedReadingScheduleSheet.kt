package com.bookclub.app.feature.sharedreading.components

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.feature.clubs.services.contract.APISharedReadingRound
import com.bookclub.app.feature.sharedreading.models.showDateTimePicker
import com.bookclub.app.feature.sharedreading.models.formatSharedDate
import com.bookclub.app.ui.*
import com.bookclub.app.ui.components.*
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.launch

@Composable
internal fun SharedReadingScheduleSheet(round: APISharedReadingRound, isSubmitting: Boolean,
    onConfirm: suspend (Instant, Int) -> Boolean) {
    val copy = LocalProductCopy.current.bookclubCopy(LocalAppSettings.current.language)
    val dismiss = LocalDismiss.current; val scope = LocalBookclubTaskScope.current; val context = LocalContext.current
    var startsAt by remember(round.id) {
        val earliest = Instant.now().plusSeconds(60)
        mutableStateOf(runCatching { Instant.parse(round.startsAt).coerceAtLeast(earliest) }.getOrDefault(earliest))
    }
    val duration = remember(round.id) { mutableStateOf(round.durationDays.coerceIn(1, 365)) }
    var didFail by remember { mutableStateOf(false) }
    SharedReadingSelectionSheet(copy, false, dismiss, footer = {
        BookclubButton(copy.text("sharedReadingSaveSchedule"), {
            if (!isSubmitting) {
                didFail = false
                scope.launch { if (onConfirm(startsAt, duration.value)) dismiss() else didFail = true }
            }
        }, enabled = !isSubmitting)
    }) {
        Text(copy.text("sharedReadingEditSchedule"))
        if (didFail) BookclubNotice(copy.text("sharedReadingUpdateFailed"), true)
        Text(copy.text("sharedReadingTimingSection"))
        OutlinedButton({ showDateTimePicker(context, startsAt.atZone(ZoneId.systemDefault())) { startsAt = it.toInstant() } }) {
            Text(copy.text("sharedReadingStartsLabel") + ": " + formatSharedDate(startsAt.toString(), copy.language))
        }
        SharedReadingDurationPicker(duration, copy)
    }
}
