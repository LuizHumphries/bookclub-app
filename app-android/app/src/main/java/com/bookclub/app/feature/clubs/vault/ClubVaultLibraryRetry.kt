package com.bookclub.app.feature.clubs.vault

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.userbook.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

/** Library load-failure notice with its tonal retry action. */
@Composable
internal fun ClubVaultLibraryRetry(
    isLoading: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onRetry: () -> Unit,
) {
    BookclubNotice(copy.text("libraryLoadFailed", language), true)
    BookclubButton(
        copy.text("libraryRetry", language),
        onClick = onRetry,
        variant = BookclubButtonVariant.Tonal,
        size = BookclubButtonSize.Medium,
        enabled = !isLoading,
    )
}
