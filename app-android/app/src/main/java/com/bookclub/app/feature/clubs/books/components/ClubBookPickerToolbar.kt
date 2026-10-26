package com.bookclub.app.feature.clubs.books.components

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubBookPickerToolbar(copy: BookclubCopy, onCancel: () -> Unit) {
    TextButton(onClick = onCancel) { Text(copy.cancelAction, style = BookclubThemeValues.type.labelBold, color = BookclubThemeValues.colors.primary) }
}
