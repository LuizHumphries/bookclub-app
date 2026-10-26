package com.bookclub.app.feature.sharedreading.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.sharedreading.models.SelectionGlyph
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubSelection
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun SharedReadingDurationPicker(
    duration: MutableState<Int>, copy: BookclubCopy, enabled: Boolean = true,
) {
    val largeText = LocalDensity.current.fontScale >= BookclubSelection.largeTextScale
    val presets = listOf(14 to "sharedReadingPaceQuick", 30 to "sharedReadingPaceSteady", 60 to "sharedReadingPaceLeisurely")
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
        Text(copy.text("sharedReadingRoundDuration"), style = BookclubThemeValues.type.headlineSmall)
        if (largeText) {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                presets.forEach { (days, title) -> SharedReadingDurationPreset(days, copy.text(title), duration.value == days, copy, enabled = enabled, onSelect = { duration.value = days }) }
            }
        } else {
            Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                presets.forEach { (days, title) -> SharedReadingDurationPreset(days, copy.text(title), duration.value == days, copy, onSelect = { duration.value = days }, modifier = Modifier.weight(1f), enabled = enabled) }
            }
        }
        SelectionSurface {
            Row(Modifier.fillMaxWidth().padding(BookclubSpace.gutter), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                    Text(copy.text("sharedReadingCustomDuration"), style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
                    Text(copy.text("sharedReadingDays", parameters = mapOf("days" to duration.value.toString())), style = BookclubThemeValues.type.labelBold)
                }
                listOf(-1, 1).forEach { delta ->
                    val next = (duration.value + delta).coerceIn(1, 365)
                    val label = copy.text("sharedReadingDays", parameters = mapOf("days" to next.toString()))
                    Box(
                        Modifier.size(BookclubSpace.minimumTouchTarget).semantics { contentDescription = label }
                            .bookclubPress(enabled = enabled && next != duration.value, shape = CircleShape) { duration.value = next },
                        contentAlignment = Alignment.Center,
                    ) { SelectionIcon(if (delta < 0) SelectionGlyph.Minus else SelectionGlyph.Plus, BookclubThemeValues.colors.primary) }
                }
            }
        }
    }
}
