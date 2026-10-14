package com.bookclub.app.feature.userbook

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubTextButton
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun PersonalBookDeleteNoteDialog(
    isWorking: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(copy.text("bookDeleteNoteTitle", language)) },
        text = { Text(copy.text("bookDeleteNoteBody", language)) },
        confirmButton = {
            BookclubTextButton(
                label = copy.text("bookDeleteNote", language),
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
