package com.bookclub.app.feature.userbook.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.ui.components.BookclubRating
import com.bookclub.app.ui.components.BookclubSectionTitle
import com.bookclub.app.ui.theme.BookclubSpace

@Composable
internal fun PersonalBookRatingSection(
    entry: LibraryBook,
    isWorking: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        BookclubSectionTitle(copy.text("bookRatingTitle", language))
        BookclubRating(
            value = entry.userBook.rating,
            accessibilityValue = copy.text("bookRatingTitle", language),
            onChange = if (isWorking) null else { rating -> actions.setBookRating(entry.id, rating) },
        )
    }
}
