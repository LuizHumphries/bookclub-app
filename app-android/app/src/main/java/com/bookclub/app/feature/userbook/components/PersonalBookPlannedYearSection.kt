package com.bookclub.app.feature.userbook.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.plannedYearAction
import com.bookclub.app.core.copy.plannedYearClearAction
import com.bookclub.app.core.copy.plannedYearOption
import com.bookclub.app.core.copy.plannedYearPickerTitle
import com.bookclub.app.ui.components.BookclubSectionTitle
import com.bookclub.app.ui.LocalProductLanguage
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** The account-local year a Want-to-read book is planned for. */
@Composable
internal fun PersonalBookPlannedYearSection(
    title: String,
    plannedYear: Int?,
    copy: ProductCopy,
    currentYear: Int,
    onChange: ((Int?) -> Unit)?,
) {
    val language = LocalProductLanguage.current
    val accessibilityValue = plannedYear?.let(copy::plannedYearOption)
        ?: copy.plannedYearAction(language)
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        BookclubSectionTitle(title)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(BookclubRadius.small),
            color = BookclubThemeValues.colors.surfaceContainerLow,
            border = BorderStroke(BookclubRadius.hairline, BookclubThemeValues.colors.outlineVariant),
        ) {
            Column {
                androidx.compose.material3.TextButton(
                    onClick = { expanded = true },
                    enabled = onChange != null,
                    modifier = Modifier.fillMaxWidth().heightIn(min = BookclubSpace.minimumTouchTarget)
                        .testTag("book.planned-year")
                        .semantics {
                            contentDescription = title
                            stateDescription = accessibilityValue
                        },
                    contentPadding = PaddingValues(horizontal = BookclubSpace.s2, vertical = BookclubSpace.zero),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = BookclubThemeValues.colors.onSurfaceVariant)
                        Text(
                            plannedYear?.let(copy::plannedYearOption)
                                ?: accessibilityValue,
                            modifier = Modifier.weight(1f),
                            style = BookclubThemeValues.type.labelBold,
                            color = BookclubThemeValues.colors.onSurface,
                        )
                        Icon(Icons.Outlined.ExpandMore, contentDescription = null, tint = BookclubThemeValues.colors.onSurfaceVariant)
                    }
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    (currentYear..currentYear + 10).forEach { year ->
                        DropdownMenuItem(
                            text = { Text(copy.plannedYearOption(year)) },
                            leadingIcon = if (plannedYear == year) ({ Icon(Icons.Outlined.Check, null) }) else null,
                            onClick = {
                                expanded = false
                                onChange?.invoke(year)
                            },
                        )
                    }
                    if (plannedYear != null) DropdownMenuItem(
                        text = { Text(copy.plannedYearClearAction(language)) },
                        onClick = {
                            expanded = false
                            onChange?.invoke(null)
                        },
                    )
                }
            }
        }
    }
}
