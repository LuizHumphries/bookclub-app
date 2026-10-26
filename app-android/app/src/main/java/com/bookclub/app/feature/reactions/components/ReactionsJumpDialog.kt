package com.bookclub.app.feature.reactions.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.ui.theme.BookclubSpace

@Composable
internal fun ReactionsJumpDialog(
    totalPages: Long,
    initialPage: Long?,
    copy: BookclubCopy,
    onDismiss: () -> Unit,
    onShowAll: () -> Unit,
    onJump: (Long) -> Unit,
) {
    var value by remember(initialPage) { mutableStateOf(initialPage?.toString().orEmpty()) }
    val page = value.toLongOrNull()
    val canJump = page != null && page in 0L..totalPages
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(copy.text("reactionsJumpToPage")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                Text(copy.text("reactionsJumpBody", parameters = mapOf("total" to totalPages.toString())))
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text(copy.text("reactionsPagePlaceholder")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                if (initialPage != null) {
                    ReactionsShowAllAction(
                        label = copy.text("reactionsShowAll"),
                        onClick = onShowAll,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = canJump,
                onClick = { page?.let(onJump) },
            ) { Text(copy.text("reactionsJump")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(copy.text("bookCancel")) }
        },
    )
}
