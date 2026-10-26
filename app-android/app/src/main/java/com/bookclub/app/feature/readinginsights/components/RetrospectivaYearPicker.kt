package com.bookclub.app.feature.readinginsights.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.retrospectivaTitle
import com.bookclub.app.core.copy.retrospectivaYear
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant

@Composable
internal fun RetrospectivaYearPicker(
    years: List<Int>,
    selectedYear: Int?,
    copy: BookclubCopy,
    onSelect: (Int) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    androidx.compose.foundation.layout.Box {
        BookclubButton(
            label = selectedYear?.let(copy::retrospectivaYear) ?: copy.retrospectivaTitle,
            onClick = { expanded = true },
            variant = BookclubButtonVariant.Tonal,
            size = BookclubButtonSize.Medium,
            leadingIcon = Icons.Outlined.CalendarMonth,
            modifier = Modifier.testTag("retrospectiva.year"),
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            years.forEach { year ->
                DropdownMenuItem(
                    text = { Text(copy.retrospectivaYear(year)) },
                    onClick = { expanded = false; onSelect(year) },
                )
            }
        }
    }
}
