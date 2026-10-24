package com.bookclub.app.feature.auth.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubDropdownMenuItem
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

/** Month and year selects with no preselected value; null means "not chosen yet". */
@Composable
internal fun BirthDatePicker(
    month: Int?,
    year: Int?,
    onMonthChange: (Int?) -> Unit,
    onYearChange: (Int?) -> Unit,
    copy: ProductCopy,
    language: ProductLanguage,
    idPrefix: String,
    modifier: Modifier = Modifier,
) {
    val locale = Locale.forLanguageTag(language.tag)
    val placeholder = copy.text("ageSelectPlaceholder", language)
    val currentYear = LocalDate.now().year
    val months = (1..12).map { value ->
        value to Month.of(value).getDisplayName(TextStyle.FULL_STANDALONE, locale)
            .replaceFirstChar { it.titlecase(locale) }
    }
    val years = (currentYear downTo currentYear - 100).map { it to it.toString() }
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        BirthSelect(
            label = copy.text("ageMonthLabel", language),
            placeholder = placeholder,
            options = months,
            selected = month,
            onSelect = onMonthChange,
            tag = "$idPrefix.birth-month",
            modifier = Modifier.weight(1f),
        )
        BirthSelect(
            label = copy.text("ageYearLabel", language),
            placeholder = placeholder,
            options = years,
            selected = year,
            onSelect = onYearChange,
            tag = "$idPrefix.birth-year",
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun BirthSelect(
    label: String,
    placeholder: String,
    options: List<Pair<Int, String>>,
    selected: Int?,
    onSelect: (Int?) -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    val colors = BookclubThemeValues.colors
    var expanded by remember { mutableStateOf(false) }
    val shown = options.firstOrNull { it.first == selected }?.second ?: placeholder
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
        Text(label, style = BookclubThemeValues.type.labelBold, color = colors.onSurfaceVariant)
        Box {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = BookclubSpace.controlHeight)
                    .border(
                        BookclubSpace.selectFieldBorderWidth,
                        colors.outlineVariant,
                        RoundedCornerShape(BookclubRadius.input),
                    )
                    .bookclubPress(
                        role = Role.DropdownList,
                        shape = RoundedCornerShape(BookclubRadius.input),
                        onClick = { expanded = true },
                    )
                    .padding(horizontal = BookclubSpace.cardPadding)
                    .testTag(tag)
                    .semantics { contentDescription = "$label, $shown" },
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    shown,
                    style = BookclubThemeValues.type.bodyMedium,
                    color = if (selected == null) colors.onSurfaceVariant else colors.onSurface,
                )
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                BookclubDropdownMenuItem(
                    label = placeholder,
                    onClick = { onSelect(null); expanded = false },
                    modifier = Modifier.testTag("$tag.option.none"),
                )
                options.forEach { (value, text) ->
                    BookclubDropdownMenuItem(
                        label = text,
                        onClick = { onSelect(value); expanded = false },
                        modifier = Modifier.testTag("$tag.option.$value"),
                    )
                }
            }
        }
    }
}
