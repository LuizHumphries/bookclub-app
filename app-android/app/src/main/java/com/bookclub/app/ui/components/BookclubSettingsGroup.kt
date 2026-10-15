package com.bookclub.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bookclub.app.ui.theme.BookclubSpace

@Composable
fun BookclubSettingsGroup(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(BookclubSpace.sectionContent)) {
        BookclubSectionTitle(title)
        BookclubCard(
            contentPadding = BookclubSpace.zero,
            contentSpacing = BookclubSpace.zero,
            content = content,
        )
    }
}
