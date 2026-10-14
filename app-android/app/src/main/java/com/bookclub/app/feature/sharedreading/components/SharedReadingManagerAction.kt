package com.bookclub.app.feature.sharedreading.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.feature.sharedreading.models.SelectionGlyph
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubAccent
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSelection
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun SharedReadingManagerAction(title: String, detail: String, glyph: SelectionGlyph, accent: BookclubAccent, enabled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(BookclubRadius.card)
    Row(
        Modifier.fillMaxWidth().heightIn(min = BookclubSelection.rowHeight)
            .background(BookclubThemeValues.colors.surfaceContainerLow, shape)
            .bookclubPress(enabled = enabled, shape = shape, onClick = onClick)
            .padding(BookclubSpace.stackSm),
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm), verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(BookclubSpace.minimumTouchTarget).background(accent.fill, CircleShape), contentAlignment = Alignment.Center) {
            SelectionIcon(glyph, accent.ink)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
            Text(title, style = BookclubThemeValues.type.labelBold)
            Text(detail, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
        }
        Box(Modifier.size(BookclubSpace.s4).background(accent.fill, CircleShape), contentAlignment = Alignment.Center) {
            SelectionIcon(SelectionGlyph.Arrow, accent.ink, Modifier.size(BookclubIconSize.small))
        }
    }
}
