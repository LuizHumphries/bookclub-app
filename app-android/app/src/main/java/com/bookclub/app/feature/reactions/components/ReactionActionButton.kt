package com.bookclub.app.feature.reactions.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubReactionsPageMetric
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ReactionActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tint: androidx.compose.ui.graphics.Color = BookclubThemeValues.colors.onSurfaceVariant,
    background: androidx.compose.ui.graphics.Color,
) {
    Box(
        modifier = Modifier
            .size(BookclubReactionsPageMetric.rowActionBox)
            .bookclubPress(shape = CircleShape, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(BookclubReactionsPageMetric.rowActionPaint)
                .background(background, CircleShape),
        )
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(BookclubIconSize.medium),
            tint = tint,
        )
    }
}
