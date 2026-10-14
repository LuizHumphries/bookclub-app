package com.bookclub.app.feature.sharedreading.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubSpace

@Composable
internal fun SharedReadingUnavailableState(
    error: String?,
    copy: ProductCopy,
    language: ProductLanguage,
    onRetry: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        BookclubNotice(error ?: copy.text("sharedReadingStateUnavailable", language), true)
        BookclubButton(
            copy.text("clubRetry", language),
            onClick = onRetry,
            variant = BookclubButtonVariant.Tonal,
            size = BookclubButtonSize.Medium,
        )
    }
}
