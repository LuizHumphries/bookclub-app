package com.bookclub.app.feature.sharedreading.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun SharedReadingDurationControl(
    value: Int,
    copy: BookclubCopy,
    showsPresets: Boolean = false,
    onValueChange: (Int) -> Unit,
) {
    val duration = value.coerceIn(1, 365)
    if (showsPresets) {
        val latestDuration = rememberUpdatedState(duration)
        val latestChange = rememberUpdatedState(onValueChange)
        val binding = remember {
            object : MutableState<Int> {
                override var value get() = latestDuration.value; set(value) { latestChange.value(value) }
                override fun component1() = this.value
                override fun component2(): (Int) -> Unit = { this.value = it }
            }
        }
        SharedReadingDurationPicker(binding, copy)
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
        Text(
            copy.text("sharedReadingDurationLabel"),
            style = BookclubThemeValues.type.labelBold,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val previous = (duration - 1).coerceAtLeast(1)
            OutlinedButton(
                onClick = { onValueChange(previous) },
                enabled = duration > 1,
            ) {
                Icon(
                    Icons.Outlined.Remove,
                    contentDescription = copy.text(
                        "sharedReadingDays",
                        parameters = mapOf("days" to previous.toString()),
                    ),
                )
            }
            Text(
                copy.text(
                    "sharedReadingDays",
                    parameters = mapOf("days" to duration.toString()),
                ),
                style = BookclubThemeValues.type.bodyMedium,
            )
            val next = (duration + 1).coerceAtMost(365)
            OutlinedButton(
                onClick = { onValueChange(next) },
                enabled = duration < 365,
            ) {
                Icon(
                    Icons.Outlined.Add,
                    contentDescription = copy.text(
                        "sharedReadingDays",
                        parameters = mapOf("days" to next.toString()),
                    ),
                )
            }
        }
    }
}
