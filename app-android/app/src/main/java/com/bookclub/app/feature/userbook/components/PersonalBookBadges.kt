package com.bookclub.app.feature.userbook.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.core.product.userbook.ReadingStatus
import com.bookclub.app.feature.userbook.models.bookCategory
import com.bookclub.app.feature.userbook.models.statusLabel
import com.bookclub.app.ui.components.BookclubStatusBadge
import com.bookclub.app.ui.components.BookclubStatusBadgeTone
import com.bookclub.app.ui.theme.BookclubSpace

/** Reading-status badge plus the optional category badge. */
@Composable
internal fun PersonalBookBadges(entry: LibraryBook, copy: ProductCopy, language: ProductLanguage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BookclubStatusBadge(
            statusLabel(entry, copy, language),
            tone = if (entry.status == ReadingStatus.Reading || entry.status == ReadingStatus.Completed) {
                BookclubStatusBadgeTone.Progress
            } else {
                BookclubStatusBadgeTone.Neutral
            },
        )
        bookCategory(entry, copy, language)?.let { BookclubStatusBadge(it) }
    }
}
