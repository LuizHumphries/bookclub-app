package com.bookclub.app.feature.clubs.vault

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.userbook.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

/** The empty state for a club book that could not be loaded, with its retry. */
@Composable
internal fun ClubVaultLoadError(
    copy: ProductCopy,
    language: ProductLanguage,
    onRetry: () -> Unit,
) {
    BookclubEmptyState(
        copy.text("clubLoadFailedTitle", language),
        copy.text("clubLoadFailed", language),
        Icons.Outlined.AutoStories,
        accent = BookclubThemeValues.accents.lagoon,
        action = copy.text("clubRetry", language),
        onAction = onRetry,
    )
}
