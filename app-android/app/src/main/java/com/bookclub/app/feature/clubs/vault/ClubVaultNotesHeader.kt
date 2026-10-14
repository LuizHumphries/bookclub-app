package com.bookclub.app.feature.clubs.vault

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.userbook.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

/** The "Notes" title with the add action beside it, which only exists once the reader has the book. */
@Composable
internal fun ClubVaultNotesHeader(
    copy: ProductCopy,
    language: ProductLanguage,
    tab: String,
    hasOwnReview: Boolean,
    canAdd: Boolean,
    onAdd: (() -> Unit)?,
) {
    BookclubSectionTitle(
        title = copy.text("bookNotesTitle", language),
        leadingIcon = Icons.Outlined.FormatQuote,
        leadingIconSize = BookclubIconSize.large,
        leadingIconTint = BookclubThemeValues.grades.goldDeep,
        actionLabel = if (canAdd) {
            copy.text(
                when {
                    tab == AnnotationKind.NOTE -> "clubVaultAddNote"
                    hasOwnReview -> "bookEditReviewShort"
                    else -> "clubVaultAddReview"
                },
                language,
            )
        } else {
            null
        },
        onAction = onAdd,
    )
}
