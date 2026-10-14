package com.bookclub.app.feature.reactions.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.theme.BookclubSpace

@Composable
internal fun ReactionsJumpDialog(
    value: String,
    onValueChange: (String) -> Unit,
    hasExactPage: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onDismiss: () -> Unit,
    onShowAll: () -> Unit,
    onJump: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(copy.text("reactionsJumpToPage", language)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                OutlinedTextField(
                    value = value,
                    onValueChange = { value -> onValueChange(value.filter(Char::isDigit).take(6)) },
                    label = { Text(copy.text("reactionsPagePlaceholder", language)) },
                    singleLine = true,
                )
                if (hasExactPage) {
                    ReactionsShowAllAction(
                        label = copy.text("reactionsShowAll", language),
                        onClick = onShowAll,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onJump) { Text(copy.text("reactionsJump", language)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(copy.text("bookCancel", language)) }
        },
    )
}
