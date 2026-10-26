package com.bookclub.app.feature.library.components

import com.bookclub.app.feature.library.models.*

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.bookclub.app.ui.components.BookclubZoomScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.library.components.LibraryPlannedYearMenu
import com.bookclub.app.ui.components.bookclubZoomSource
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubProgressBar
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubLibraryCardMetric
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubShadows
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.bookclubShadow

@Composable
internal fun LibraryTile(
    entry: LibraryBook,
    copy: BookclubCopy,
    modifier: Modifier = Modifier,
    plannedYearBase: Int = java.time.LocalDate.now().year,
    onSetPlannedYear: ((Int?) -> Unit)? = null,
    namespace: BookclubZoomScope? = null,
    onOpen: () -> Unit,
) {
    val shape = RoundedCornerShape(BookclubRadius.card)
    val restingShadow = BookclubShadows.level1()
    val tile: @Composable () -> Unit = {
        Surface(
            modifier = Modifier.fillMaxWidth().bookclubShadow(restingShadow, shape),
            shape = shape,
            color = BookclubThemeValues.colors.surfaceContainerLowest,
        ) {
            Column(
                Modifier.padding(BookclubLibraryCardMetric.cardInset),
                verticalArrangement = Arrangement.spacedBy(BookclubLibraryCardMetric.contentGap),
            ) {
                BookclubCover(
                    entry.book.title,
                    entry.book.coverURL,
                    modifier = Modifier.padding(horizontal = BookclubLibraryCardMetric.coverInlineInset).bookclubZoomSource(entry.id, namespace),
                    width = BookclubCoverMetric.mediumWidth,
                    fillsWidth = true,
                )
                LibraryMetadataSlot(
                    title = {
                        Text(entry.book.title, style = BookclubThemeValues.type.labelBold, maxLines = BookclubLibraryCardMetric.titleLineCount, overflow = TextOverflow.Ellipsis)
                    },
                    author = {
                        Text(entry.book.authorLine, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant, maxLines = BookclubLibraryCardMetric.authorLineCount, overflow = TextOverflow.Ellipsis)
                    },
                )
                LibraryTileFooter(entry, copy)
            }
        }
    }
    if (onSetPlannedYear == null) {
        androidx.compose.foundation.layout.Box(modifier) { tile() }
    } else {
        LibraryPlannedYearMenu(
            entry = entry,
            copy = copy,
            currentYear = plannedYearBase,
            onSelect = onSetPlannedYear,
            onOpenBook = onOpen,
            modifier = modifier,
            content = tile,
        )
    }
}

@Composable
private fun LibraryTileFooter(
    entry: LibraryBook,
    copy: BookclubCopy,
) {
    LibraryStatusSlot {
        when {
            // Tiles keep the inline mark: their footer is a fixed single line so a grid of
            // covers stays aligned. A fraction is a value and a badge cannot carry one, so a
            // reading book keeps the measurable mint track.
            entry.isFinished -> Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = BookclubThemeValues.colors.tertiary,
                    modifier = Modifier.size(BookclubIconSize.small),
                )
                Spacer(Modifier.width(BookclubSpace.micro))
                Text(
                    copy.text("libraryFinishedBadge"),
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.tertiary,
                    maxLines = 1,
                )
            }
            entry.record != null -> BookclubProgressBar(entry.fraction, Modifier.fillMaxWidth())
            else -> Text(
                entry.userBook.plannedYear?.let(copy::plannedYearBadge) ?: copy.text("bookStatusWantToRead"),
                style = BookclubThemeValues.type.labelSmall,
                color = BookclubThemeValues.colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
