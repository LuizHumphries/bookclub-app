package com.bookclub.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubThemeValues

/** The library's compact grid/list switch, shared by other book collections. */
@Composable
fun BookclubViewModeToggle(
    showsGrid: Boolean,
    gridLabel: String,
    listLabel: String,
    onGridSelected: () -> Unit,
    onListSelected: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pill = RoundedCornerShape(BookclubRadius.pill)
    Surface(
        modifier = modifier,
        shape = pill,
        color = BookclubThemeValues.colors.surfaceContainerLow,
    ) {
        Row {
            BookclubIconButton(
                icon = Icons.Outlined.GridView,
                contentDescription = gridLabel,
                onClick = onGridSelected,
                modifier = Modifier.background(
                    if (showsGrid) BookclubThemeValues.colors.primaryFixed else Color.Transparent,
                    pill,
                ),
                tint = if (showsGrid) BookclubThemeValues.colors.onPrimaryFixedVariant
                else BookclubThemeValues.colors.onSurfaceVariant,
                shape = pill,
            )
            BookclubIconButton(
                icon = Icons.AutoMirrored.Outlined.ViewList,
                contentDescription = listLabel,
                onClick = onListSelected,
                modifier = Modifier.background(
                    if (!showsGrid) BookclubThemeValues.colors.primaryFixed else Color.Transparent,
                    pill,
                ),
                tint = if (!showsGrid) BookclubThemeValues.colors.onPrimaryFixedVariant
                else BookclubThemeValues.colors.onSurfaceVariant,
                shape = pill,
            )
        }
    }
}
