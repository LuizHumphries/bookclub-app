package com.bookclub.app.feature.sharedreading.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.sharedreading.SharedReadingRound
import com.bookclub.app.feature.sharedreading.models.canStartSharedReadingRound
import com.bookclub.app.ui.theme.BookclubSpace

@Composable
internal fun SharedReadingRoundActions(
    round: SharedReadingRound,
    isMutating: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onEdit: () -> Unit,
    onAction: (String, Int?) -> Unit,
) {
    if (round.state == "scheduled") {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            OutlinedButton(onClick = onEdit, enabled = !isMutating) {
                Text(copy.text("sharedReadingEditSchedule", language))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                if (canStartSharedReadingRound(round)) {
                    OutlinedButton(
                        onClick = { onAction("start", null) },
                        enabled = !isMutating,
                    ) {
                        Text(copy.text("sharedReadingStartNow", language))
                    }
                }
                OutlinedButton(
                    onClick = { onAction("cancel", null) },
                    enabled = !isMutating,
                ) {
                    Text(copy.text("sharedReadingCancelRound", language))
                }
            }
        }
    } else if (round.state == "active") {
        var showingExtensions by remember(round.id) { mutableStateOf(false) }
        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            Column {
                OutlinedButton(
                    onClick = { showingExtensions = true },
                    enabled = !isMutating,
                ) {
                    Text(copy.text("sharedReadingExtend", language))
                }
                DropdownMenu(
                    expanded = showingExtensions,
                    onDismissRequest = { showingExtensions = false },
                ) {
                    listOf(7, 14, 30).forEach { days ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    copy.text(
                                        "sharedReadingExtendDays",
                                        language,
                                        parameters = mapOf("days" to days.toString()),
                                    )
                                )
                            },
                            onClick = {
                                showingExtensions = false
                                onAction("extend", days)
                            },
                        )
                    }
                }
            }
            OutlinedButton(
                onClick = { onAction("finalize", null) },
                enabled = !isMutating,
            ) {
                Text(copy.text("sharedReadingFinalize", language))
            }
        }
    }
}
