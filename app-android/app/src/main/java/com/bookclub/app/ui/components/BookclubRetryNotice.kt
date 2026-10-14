package com.bookclub.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bookclub.app.ui.theme.BookclubSpace

/** Error notice with a trailing retry text button. */
@Composable
fun BookclubRetryNotice(
    text: String,
    retryLabel: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
    ) {
        BookclubNotice(text = text, isError = true)
        BookclubTextButton(
            label = retryLabel,
            onClick = onRetry,
        )
    }
}
