package com.bookclub.app.feature.clubs.books

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.style.TextOverflow
import com.bookclub.app.ui.theme.BookclubThemeValues
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

@Composable
internal fun ClubBookSignal(text: String, singleLine: Boolean) {
    Text(
        text,
        style = BookclubThemeValues.type.labelSmall,
        color = BookclubThemeValues.colors.onSurfaceVariant,
        maxLines = if (singleLine) 1 else Int.MAX_VALUE,
        overflow = if (singleLine) TextOverflow.Ellipsis else TextOverflow.Clip,
    )
}
