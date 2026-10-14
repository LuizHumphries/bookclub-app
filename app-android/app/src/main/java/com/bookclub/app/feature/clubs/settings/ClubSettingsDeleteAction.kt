package com.bookclub.app.feature.clubs.settings

import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant

/** The destructive action at the foot of the form. */
@Composable
fun ClubSettingsDeleteAction(copy: ProductCopy, language: ProductLanguage, onDelete: () -> Unit) {
    BookclubButton(
        copy.text("clubDeleteAction", language),
        onClick = onDelete,
        variant = BookclubButtonVariant.Danger,
        size = BookclubButtonSize.Medium,
    )
}
