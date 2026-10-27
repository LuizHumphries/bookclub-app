package com.bookclub.app.feature.clubs.detail.components

import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubNotice

/** The pending past-read reviews failed to load: the message and a retry. */
@Composable
internal fun ClubPastReadReviewError(
    copy: BookclubCopy, message: String, isLoading: Boolean, onRetry: () -> Unit,
) {
    BookclubNotice(message, true)
    BookclubButton(
        copy.text("clubRetry"),
        onClick = onRetry,
        variant = BookclubButtonVariant.Text,
        size = BookclubButtonSize.Medium,
        enabled = !isLoading,
        isLoading = isLoading,
    )
}
