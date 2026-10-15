package com.bookclub.app.feature.reactions.composer

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubSpace

/** Scrollable composer body: error notices followed by the active step slot. */
@Composable
internal fun ColumnScope.PageReactionComposerBody(
    scrollState: ScrollState,
    errorMessage: String?,
    mediaError: String?,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(horizontal = BookclubSpace.pageHorizontalInset)
            .padding(top = BookclubSpace.stackLg, bottom = BookclubSpace.stackSm),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
    ) {
        errorMessage?.let { BookclubNotice(text = it, isError = true) }
        mediaError?.let { BookclubNotice(text = it, isError = true) }
        content()
    }
}
