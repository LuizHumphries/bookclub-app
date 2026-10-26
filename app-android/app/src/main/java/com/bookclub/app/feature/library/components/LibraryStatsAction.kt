package com.bookclub.app.feature.library.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.advancedStatsTitle
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant

@Composable
internal fun LibraryStatsAction(copy: BookclubCopy, onOpen: () -> Unit) {
    BookclubButton(
        label = copy.advancedStatsTitle,
        onClick = onOpen,
        variant = BookclubButtonVariant.Tonal,
        size = BookclubButtonSize.Medium,
        leadingIcon = Icons.Outlined.BarChart,
        modifier = Modifier.testTag("library.stats.open"),
    )
}
