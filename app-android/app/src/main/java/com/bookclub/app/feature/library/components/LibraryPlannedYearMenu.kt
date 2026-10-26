package com.bookclub.app.feature.library.components

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForwardIos
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.plannedYearClearAction
import com.bookclub.app.core.copy.plannedYearAction
import com.bookclub.app.core.copy.plannedYearOption
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.ui.LocalProductLanguage
import com.bookclub.app.ui.components.rememberBookclubPressIndication
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.BookclubIconSize

/** Android context-menu equivalent of iOS `LibraryPlannedYearMenu`. */
@Composable
internal fun LibraryPlannedYearMenu(
    entry: LibraryBook,
    copy: ProductCopy,
    currentYear: Int,
    onSelect: (Int?) -> Unit,
    onOpenBook: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    content: @Composable () -> Unit,
) {
    val language = LocalProductLanguage.current
    val plannedYear = entry.userBook.plannedYear
    var expanded by remember(entry.id) { mutableStateOf(false) }
    var choosingYear by remember(entry.id) { mutableStateOf(false) }
    val interactionSource = remember(entry.id) { MutableInteractionSource() }
    val indication = rememberBookclubPressIndication(
        shape = RectangleShape,
        restingShadow = null,
        pressShadow = null,
    )
    Box(
        modifier.combinedClickable(
            interactionSource = interactionSource,
            indication = indication,
            role = Role.Button,
            onClick = onOpenBook,
            onLongClick = { if (entry.isWantToRead) { choosingYear = false; expanded = true } },
        ),
    ) {
        content()
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(copy.plannedYearAction(language)) },
                leadingIcon = { Icon(Icons.Outlined.CalendarMonth, null) },
                trailingIcon = {
                    Icon(
                        if (choosingYear) Icons.Outlined.KeyboardArrowDown else Icons.AutoMirrored.Outlined.ArrowForwardIos,
                        null,
                        Modifier.size(BookclubIconSize.small),
                    )
                },
                onClick = { choosingYear = !choosingYear },
            )
            if (choosingYear) {
                HorizontalDivider()
                (currentYear..currentYear + 10).forEach { year ->
                    DropdownMenuItem(
                        text = { Text(copy.plannedYearOption(year)) },
                        modifier = Modifier.semantics { selected = plannedYear == year },
                        leadingIcon = if (plannedYear == year) ({ Icon(Icons.Outlined.Check, null) }) else null,
                        onClick = {
                            expanded = false
                            onSelect(year)
                        },
                    )
                }
                if (plannedYear != null) {
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text(copy.plannedYearClearAction(language), color = BookclubThemeValues.colors.error) },
                        leadingIcon = { Icon(Icons.Outlined.Close, null, tint = BookclubThemeValues.colors.error) },
                        onClick = {
                            expanded = false
                            onSelect(null)
                        },
                    )
                }
            }
        }
    }
}
