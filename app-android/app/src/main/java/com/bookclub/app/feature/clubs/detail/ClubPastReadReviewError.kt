package com.bookclub.app.feature.clubs.detail

import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubNotice

/** The pending past-read reviews failed to load: the message and a retry. */
@Composable
internal fun ClubPastReadReviewError(
    message: String,
    isLoading: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onRetry: () -> Unit,
) {
    BookclubNotice(message, true)
    BookclubButton(
        copy.text("clubRetry", language),
        onClick = onRetry,
        variant = BookclubButtonVariant.Text,
        size = BookclubButtonSize.Medium,
        enabled = !isLoading,
        isLoading = isLoading,
    )
}
