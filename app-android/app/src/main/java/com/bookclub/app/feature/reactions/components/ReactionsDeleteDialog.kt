package com.bookclub.app.feature.reactions.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ReactionsDeleteDialog(
    copy: ProductCopy,
    language: ProductLanguage,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(copy.text("reactionsDeleteTitle", language)) },
        text = { Text(copy.text("reactionsDeleteBody", language)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(copy.text("reactionsDeleteAction", language), color = BookclubThemeValues.colors.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(copy.text("bookCancel", language)) }
        },
    )
}
