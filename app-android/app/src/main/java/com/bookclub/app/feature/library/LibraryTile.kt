package com.bookclub.app.feature.library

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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.library.LibraryEntry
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

@Composable
internal fun LibraryTile(
    entry: LibraryEntry,
    copy: ProductCopy,
    language: ProductLanguage,
    modifier: Modifier,
    onOpen: () -> Unit,
) {
    val shape = RoundedCornerShape(BookclubRadius.card)
    val restingShadow = BookclubShadows.level1()
    Surface(
        modifier = modifier.bookclubPress(
            role = Role.Button,
            shape = shape,
            restingShadow = restingShadow,
            onClick = onOpen,
        ),
        shape = shape,
        color = BookclubThemeValues.colors.surfaceContainerLowest,
        shadowElevation = BookclubSpace.zero,
    ) {
        Column(
            Modifier.padding(BookclubLibraryCardMetric.cardInset),
            verticalArrangement = Arrangement.spacedBy(BookclubLibraryCardMetric.contentGap),
        ) {
            BookclubCover(
                entry.book.title,
                entry.book.normalizedCoverUrl,
                modifier = Modifier.padding(horizontal = BookclubLibraryCardMetric.coverInlineInset),
                // iOS lets the grid column stretch the .md cover while keeping the
                // .md fallback type role. `fillsWidth` owns the slot explicitly;
                // intrinsic bitmap dimensions never participate in measurement.
                width = BookclubCoverMetric.mediumWidth,
                fillsWidth = true,
            )
            LibraryMetadataSlot(
                title = {
                    Text(
                        entry.book.title,
                        style = BookclubThemeValues.type.labelBold,
                        maxLines = BookclubLibraryCardMetric.titleLineCount,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                author = {
                    Text(
                        entry.book.authorLine,
                        style = BookclubThemeValues.type.labelSmall,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                        maxLines = BookclubLibraryCardMetric.authorLineCount,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
            LibraryTileFooter(entry, copy, language)
        }
    }
}

@Composable
private fun LibraryTileFooter(
    entry: LibraryEntry,
    copy: ProductCopy,
    language: ProductLanguage,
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
                    copy.text("libraryFinishedBadge", language),
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.tertiary,
                    maxLines = 1,
                )
            }
            entry.currentRecord != null -> BookclubProgressBar(entry.fraction, Modifier.fillMaxWidth())
            else -> Text(
                copy.text("bookStatusWantToRead", language),
                style = BookclubThemeValues.type.labelSmall,
                color = BookclubThemeValues.colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
