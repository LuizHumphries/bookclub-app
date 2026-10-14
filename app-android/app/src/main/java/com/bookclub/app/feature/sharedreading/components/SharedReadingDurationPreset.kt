package com.bookclub.app.feature.sharedreading.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.sharedreading.models.SelectionGlyph
import com.bookclub.app.ui.components.bookclubSelectable
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSelection
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun SharedReadingDurationPreset(
    days: Int, title: String, isSelected: Boolean, copy: ProductCopy, language: ProductLanguage,
    modifier: Modifier = Modifier, enabled: Boolean, onClick: () -> Unit,
) {
    val colors = BookclubThemeValues.colors
    val ink = if (isSelected) colors.onPrimaryFixedVariant else colors.onSurface
    val label = copy.text("sharedReadingDays", language, parameters = mapOf("days" to days.toString()))
    SelectionSurface(
        modifier.fillMaxWidth().semantics { contentDescription = "$label, $title" }
            .bookclubSelectable(isSelected, enabled, Role.RadioButton, RoundedCornerShape(BookclubRadius.input), onClick),
        fill = if (isSelected) colors.primaryFixed else colors.surfaceContainerLowest,
        rim = if (isSelected) colors.primaryTint10 else colors.surfaceContainerLow,
    ) {
        Column(Modifier.fillMaxWidth().padding(BookclubSpace.stackSm), verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro), verticalAlignment = Alignment.Bottom) {
                Text(days.toString(), style = BookclubThemeValues.type.headlineLarge, color = ink)
                Text(copy.text("sharedReadingDaysUnit", language), style = BookclubThemeValues.type.labelSmall, color = ink)
            }
            Canvas(Modifier.fillMaxWidth().height(BookclubSelection.calendarHeight)) {
                val columns = BookclubSelection.calendarColumns
                val rows = BookclubSelection.calendarRows
                val gap = BookclubSelection.calendarGap.toPx()
                val width = (size.width - (columns - 1) * gap) / columns
                val height = (size.height - (rows - 1) * gap) / rows
                val filledRows = if (days == 14) 1 else if (days == 30) 2 else 4
                repeat(rows) { row -> repeat(columns) { col ->
                    drawRoundRect(colors.primary.copy(alpha = if (row < filledRows) 1f else BookclubSelection.quietOpacity), Offset(col * (width + gap), row * (height + gap)), Size(width, height), CornerRadius(BookclubSelection.calendarDotRadius.toPx()))
                } }
            }
            Text(title, style = BookclubThemeValues.type.labelSmall, color = ink, minLines = 2)
            SelectionIcon(if (isSelected) SelectionGlyph.Check else SelectionGlyph.Radio, ink, Modifier.size(BookclubIconSize.medium))
        }
    }
}
