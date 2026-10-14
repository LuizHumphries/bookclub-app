package com.bookclub.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bookclub.app.ui.theme.BookclubSpace

/**
 * Every group of pill buttons on a page, card or sheet: one column, every button the full width
 * of its container, `stackSm` apart, main action first (solid, then ghost or tonal, then text).
 * Mirrors iOS `BookclubActionGroup`; see "Button groups" in `design-system/components.md`.
 */
@Composable
fun BookclubActionGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        content = content,
    )
}
