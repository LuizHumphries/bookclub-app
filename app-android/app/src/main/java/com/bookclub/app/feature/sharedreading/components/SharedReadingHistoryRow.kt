package com.bookclub.app.feature.sharedreading.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubBook
import com.bookclub.app.core.product.sharedreading.SharedReadingRound
import com.bookclub.app.feature.sharedreading.models.formatSharedDate
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun SharedReadingHistoryRow(
    round: SharedReadingRound,
    books: List<ClubBook>,
    copy: ProductCopy,
    language: ProductLanguage,
) {
    BookclubCard {
        Text(
            books.firstOrNull { it.id == round.clubBookId }?.book?.title
                ?: copy.text("sharedReadingBookFallback", language),
        )
        Text(
            copy.text(
                "sharedReadingFinished",
                language,
                parameters = mapOf(
                    "date" to formatSharedDate(round.finalizedAt ?: round.deadlineAt, language)
                ),
            ),
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
    }
}
