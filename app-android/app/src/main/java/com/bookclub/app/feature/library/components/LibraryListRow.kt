package com.bookclub.app.feature.library.components

import com.bookclub.app.feature.library.models.*

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import com.bookclub.app.ui.components.BookclubZoomScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.library.components.LibraryPlannedYearMenu
import com.bookclub.app.ui.components.bookclubZoomSource
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubChevron
import com.bookclub.app.ui.components.BookclubProgressBar
import com.bookclub.app.ui.components.BookclubStatusBadge
import com.bookclub.app.ui.components.BookclubStatusBadgeTone
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubLibraryCardMetric
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun LibraryListRow(
    entry: LibraryBook,
    copy: BookclubCopy,
    plannedYearBase: Int = java.time.LocalDate.now().year,
    onSetPlannedYear: ((Int?) -> Unit)? = null,
    namespace: BookclubZoomScope? = null,
    onOpenBook: () -> Unit,
) {
    val row: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = BookclubSpace.cardPaddingLg, vertical = BookclubSpace.stackSm),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BookclubCover(entry.book.title, entry.book.coverURL, modifier = Modifier.bookclubZoomSource(entry.id, namespace), width = BookclubCoverMetric.smallWidth)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                Text(entry.book.title, style = BookclubThemeValues.type.bodyMedium, maxLines = 2)
                Text(entry.book.authorLine, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant, maxLines = 1)
                LibraryListStatus(entry, copy)
            }
            BookclubChevron(size = BookclubIconSize.small, tint = BookclubThemeValues.colors.outline)
        }
    }
    if (onSetPlannedYear == null) row() else LibraryPlannedYearMenu(
        entry = entry,
        copy = copy,
        currentYear = plannedYearBase,
        onSelect = onSetPlannedYear,
        onOpenBook = onOpenBook,
        content = row,
    )
}

@Composable
private fun LibraryListStatus(
    entry: LibraryBook,
    copy: BookclubCopy,
) {
    LibraryStatusSlot(compact = true) {
        when {
            // A list row is read left to right, so its status has to hold its own line beside
            // a small cover. The two word states take the Badge, the one status mark this
            // system has.
            entry.isFinished -> BookclubStatusBadge(
                label = copy.text("libraryFinishedBadge"),
                tone = BookclubStatusBadgeTone.Progress,
                leadingIcon = Icons.Outlined.CheckCircle,
            )
            entry.record != null -> BookclubProgressBar(
                entry.fraction,
                Modifier.widthIn(max = BookclubLibraryCardMetric.compactStatusMaxWidth).fillMaxWidth(),
            )
            else -> BookclubStatusBadge(label = entry.userBook.plannedYear?.let(copy::plannedYearBadge) ?: copy.text("bookStatusWantToRead"))
        }
    }
}
