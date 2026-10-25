package com.bookclub.app.feature.clubs.vault

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

/** The "Review" title of the club vault block. */
@Composable
internal fun ClubVaultNotesHeader(
    copy: ProductCopy,
    language: ProductLanguage,
) {
    BookclubSectionTitle(
        title = copy.text("bookReviewSectionTitle", language),
        leadingIcon = Icons.Outlined.FormatQuote,
        leadingIconSize = BookclubIconSize.large,
        leadingIconTint = BookclubThemeValues.grades.goldDeep,
    )
}
