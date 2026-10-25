package com.bookclub.app.feature.userbook.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubTextButton
import com.bookclub.app.ui.theme.BookclubThemeValues

/** Confirmation before the review is deleted. */
@Composable
internal fun PersonalBookDeleteReviewDialog(
    isWorking: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(copy.text("bookDeleteReviewTitle", language)) },
        text = { Text(copy.text("bookDeleteReviewBody", language)) },
        confirmButton = {
            BookclubTextButton(
                label = copy.text("bookDeleteReview", language),
                onClick = onConfirm,
                enabled = !isWorking,
                color = BookclubThemeValues.colors.error,
            )
        },
        dismissButton = {
            BookclubTextButton(
                label = copy.text("bookCancel", language),
                onClick = onDismiss,
            )
        },
    )
}
