package com.bookclub.app.feature.sharedreading.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.sharedreading.SharedReadingRound
import com.bookclub.app.feature.sharedreading.models.formatSharedDate
import com.bookclub.app.feature.sharedreading.models.parseInstant
import com.bookclub.app.feature.sharedreading.models.showDateTimePicker
import com.bookclub.app.ui.theme.BookclubSpace
import java.time.ZoneId
import java.time.ZonedDateTime

@Composable
internal fun SharedReadingScheduleSheet(
    round: SharedReadingRound,
    isMutating: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onConfirm: (String, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var startsAt by remember(round.id) {
        mutableStateOf(
            parseInstant(round.startsAt)?.atZone(ZoneId.systemDefault())
                ?.takeIf { it.isAfter(ZonedDateTime.now()) }
                ?: ZonedDateTime.now().plusHours(1)
        )
    }
    var duration by remember(round.id) { mutableStateOf(round.durationDays.coerceIn(1, 365)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(copy.text("sharedReadingEditSchedule", language)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                OutlinedButton(
                    onClick = { showDateTimePicker(context, startsAt) { startsAt = it } },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        copy.text(
                            "sharedReadingScheduledFor",
                            language,
                            parameters = mapOf(
                                "date" to formatSharedDate(startsAt.toInstant().toString(), language)
                            ),
                        )
                    )
                }
                SharedReadingDurationControl(
                    value = duration,
                    copy = copy,
                    language = language,
                    onValueChange = { duration = it },
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(startsAt.toInstant().toString(), duration) },
                enabled = !isMutating,
            ) {
                Text(copy.text("sharedReadingSaveSchedule", language))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(copy.text("cancelAction", language))
            }
        },
    )
}
