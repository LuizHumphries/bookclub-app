package com.bookclub.app.feature.library.components

import com.bookclub.app.feature.library.models.*

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import com.bookclub.app.ui.components.BookclubZoomScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** The list mode of the shelf: one card of divided rows. */
@Composable
internal fun LibraryList(
    entries: List<LibraryBook>,
    copy: BookclubCopy,
    plannedYearBase: Int = java.time.LocalDate.now().year,
    onSetPlannedYear: ((String, Int?) -> Unit)? = null,
    namespace: BookclubZoomScope? = null,
    onOpenBook: (String) -> Unit,
) {
    BookclubCard(contentPadding = BookclubSpace.zero, contentSpacing = BookclubSpace.zero) {
        entries.forEachIndexed { index, entry ->
            LibraryListRow(
                entry = entry,
                copy = copy,
                plannedYearBase = plannedYearBase,
                onSetPlannedYear = onSetPlannedYear?.let { onSet -> { year -> onSet(entry.id, year) } },
                namespace = namespace,
                onOpenBook = { onOpenBook(entry.id) },
            )
            if (index != entries.lastIndex) {
                Box(
                    Modifier.fillMaxWidth().height(BookclubSpace.dividerHeight)
                        .background(BookclubThemeValues.colors.outlineVariant)
                )
            }
        }
    }
}
