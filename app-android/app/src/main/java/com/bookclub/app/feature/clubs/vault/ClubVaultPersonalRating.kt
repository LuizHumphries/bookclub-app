package com.bookclub.app.feature.clubs.vault

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.userbook.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

@Composable
internal fun ClubVaultPersonalRating(
    entry: LibraryEntry,
    isMutating: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        BookclubSectionTitle(copy.text("clubVaultPersonalRatingTitle", language))
        BookclubRating(
            value = entry.userBook.rating,
            accessibilityValue = copy.text("clubVaultPersonalRatingTitle", language),
            onChange = if (isMutating) null else { rating ->
                actions.setBookRating(entry.id, rating)
            },
        )
    }
}
