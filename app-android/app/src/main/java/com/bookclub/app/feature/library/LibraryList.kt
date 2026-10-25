package com.bookclub.app.feature.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** The list mode of the shelf: one card of divided rows. */
@Composable
internal fun LibraryList(
    entries: List<LibraryBook>,
    copy: ProductCopy,
    language: ProductLanguage,
    currentYear: Int,
    onSetPlannedYear: (String, Int?) -> Unit,
    onOpenBook: (String) -> Unit,
) {
    BookclubCard(contentPadding = BookclubSpace.zero, contentSpacing = BookclubSpace.zero) {
        entries.forEachIndexed { index, entry ->
            LibraryListRow(entry, copy, language, currentYear, onSetPlannedYear) { onOpenBook(entry.id) }
            if (index != entries.lastIndex) {
                Box(
                    Modifier.fillMaxWidth().height(BookclubSpace.dividerHeight)
                        .background(BookclubThemeValues.colors.outlineVariant)
                )
            }
        }
    }
}
