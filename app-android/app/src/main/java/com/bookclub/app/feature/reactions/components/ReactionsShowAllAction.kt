package com.bookclub.app.feature.reactions.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bookclub.app.ui.components.BookclubTextButton

@Composable
internal fun ReactionsShowAllAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BookclubTextButton(
        label = label,
        onClick = onClick,
        modifier = modifier,
    )
}
