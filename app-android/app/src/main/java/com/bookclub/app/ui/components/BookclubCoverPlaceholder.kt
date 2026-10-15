package com.bookclub.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubThemeValues

/** The neutral slot iOS uses when a club has not chosen a book yet. */
@Composable
fun BookclubCoverPlaceholder(
    modifier: Modifier = Modifier,
    width: Dp = BookclubCoverMetric.smallWidth,
) {
    Surface(
        modifier = modifier.width(width).aspectRatio(BookclubCoverMetric.widthToHeightRatio),
        shape = RoundedCornerShape(BookclubRadius.cover),
        color = BookclubThemeValues.colors.surfaceContainerHigh,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                Icons.Outlined.Book,
                contentDescription = null,
                tint = BookclubThemeValues.colors.outline,
                modifier = Modifier.size(
                    if (width <= BookclubCoverMetric.smallWidth) BookclubIconSize.coverPlaceholderSmall
                    else BookclubIconSize.large,
                ),
            )
        }
    }
}
