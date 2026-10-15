package com.bookclub.app.feature.userbook.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.userbook.sheets.SheetColumn
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubThemeValues

/** Confirmation to remove the book from the library. */
@Composable
internal fun PersonalBookRemoveDialog(
    error: String?,
    isLoading: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    SheetColumn {
        Text(copy.text("bookRemoveTitle", language), style = BookclubThemeValues.type.headlineMedium)
        Text(copy.text("bookRemoveBody", language), style = BookclubThemeValues.type.bodyMedium)
        error?.let { BookclubNotice(it, true) }
        BookclubButton(
            copy.text("bookRemoveConfirm", language),
            onClick = onConfirm,
            variant = BookclubButtonVariant.Danger,
            isLoading = isLoading,
        )
        BookclubButton(copy.text("bookCancel", language), onCancel, variant = BookclubButtonVariant.Text)
    }
}
