package com.bookclub.app.feature.clubs.sheets

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant

@Composable
internal fun CancelSheet(
    language: ProductLanguage,
    copy: ProductCopy,
    actions: BookclubActions,
    enabled: Boolean = true,
) {
    BookclubButton(
        copy.text("cancelAction", language),
        actions.dismissSheet,
        variant = BookclubButtonVariant.Text,
        size = BookclubButtonSize.Medium,
        enabled = enabled,
    )
}
