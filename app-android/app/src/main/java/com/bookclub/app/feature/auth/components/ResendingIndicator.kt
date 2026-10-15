package com.bookclub.app.feature.auth.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** Inline spinner plus pending label, the iOS `ProgressView(label)` stand-in. */
@Composable
internal fun ResendingIndicator(label: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(BookclubIconSize.large),
            strokeWidth = BookclubRadius.ghostBorder,
            color = BookclubThemeValues.colors.primary,
        )
        Text(
            label,
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
    }
}
