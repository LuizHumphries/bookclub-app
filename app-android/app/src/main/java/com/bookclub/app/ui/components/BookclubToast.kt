package com.bookclub.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.bookclub.app.ui.theme.BookclubToastMetric
import com.bookclub.app.ui.theme.BookclubShadows
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.bookclubShadow

@Composable
fun BookclubToast(message: String, isError: Boolean = false, modifier: Modifier = Modifier) {
    val colors = BookclubThemeValues.colors
    Row(
        modifier = modifier
            .bookclubShadow(BookclubShadows.level2(), CircleShape)
            .clip(CircleShape)
            .background(colors.surfaceContainerLowest)
            // The center already announces the result. Keep this transient visual silent.
            .clearAndSetSemantics { }
            .padding(horizontal = BookclubSpace.gutter, vertical = BookclubSpace.stackSm),
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (isError) Icons.Filled.Error else Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = if (isError) colors.error else colors.tertiary,
            modifier = Modifier.size(BookclubToastMetric.iconSize),
        )
        Text(message, style = BookclubThemeValues.type.labelBold, color = colors.onSurface)
    }
}
