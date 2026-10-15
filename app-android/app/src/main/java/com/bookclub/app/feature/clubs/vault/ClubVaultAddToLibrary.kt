package com.bookclub.app.feature.clubs.vault

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.userbook.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

/** The prompt that puts a club book on the reader's own shelf. */
@Composable
internal fun ClubVaultAddToLibrary(
    copy: ProductCopy,
    language: ProductLanguage,
    errorMessage: String?,
    isAdding: Boolean,
    isSecondaryAction: Boolean,
    canAdd: Boolean,
    onAdd: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
    Text(
        copy.text("clubVaultPersonalEditBody", language),
        style = BookclubThemeValues.type.bodyMedium,
        color = BookclubThemeValues.colors.onSurfaceVariant,
    )
    errorMessage?.let { BookclubNotice(it, true) }
    BookclubButton(
        copy.text(
            if (isAdding) "clubVaultAddingToLibrary" else "clubVaultAddToLibrary",
            language,
        ),
        onClick = onAdd,
        variant = if (isSecondaryAction) {
            BookclubButtonVariant.Tonal
        } else {
            BookclubButtonVariant.Solid
        },
        size = if (isSecondaryAction) {
            BookclubButtonSize.Medium
        } else {
            BookclubButtonSize.Large
        },
        isLoading = isAdding,
        enabled = !isAdding && canAdd,
    )
    }
}
