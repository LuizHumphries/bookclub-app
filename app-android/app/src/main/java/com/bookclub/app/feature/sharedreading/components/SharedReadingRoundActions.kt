package com.bookclub.app.feature.sharedreading.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.services.contract.SharedReadingRoundState
import com.bookclub.app.ui.theme.BookclubSpace

@Composable
internal fun SharedReadingRoundActions(state: SharedReadingRoundState, canStart: Boolean, isSubmitting: Boolean,
    copy: BookclubCopy, onEditSchedule: () -> Unit, onStart: () -> Unit, onCancel: () -> Unit,
    onExtend: (Int) -> Unit, onFinalize: () -> Unit) {
    if (state == SharedReadingRoundState.Scheduled) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm), verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            OutlinedButton(onEditSchedule, enabled = !isSubmitting) { Text(copy.text("sharedReadingEditSchedule")) }
            if (canStart) OutlinedButton(onStart, enabled = !isSubmitting) { Text(copy.text("sharedReadingStartNow")) }
            OutlinedButton(onCancel, enabled = !isSubmitting) { Text(copy.text("sharedReadingCancelRound")) }
        }
    } else if (state == SharedReadingRoundState.Active) {
        var expanded by remember { mutableStateOf(false) }
        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            Box {
                OutlinedButton({ expanded = true }, enabled = !isSubmitting) { Text(copy.text("sharedReadingExtend")) }
                DropdownMenu(expanded, { expanded = false }) {
                    listOf(7, 14, 30).forEach { days -> DropdownMenuItem(
                        text = { Text(copy.text("sharedReadingExtendDays", parameters = mapOf("days" to days.toString()))) },
                        onClick = { expanded = false; onExtend(days) }) }
                }
            }
            OutlinedButton(onFinalize, enabled = !isSubmitting) { Text(copy.text("sharedReadingFinalize")) }
        }
    }
}
