package com.bookclub.app.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubProgressBar
import com.bookclub.app.ui.components.BookclubStatusBadge
import com.bookclub.app.ui.components.BookclubStatusBadgeTone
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
            LibraryStatus(entry, copy, language)
        }
    }
}

@Composable
internal fun LibraryListRow(
    entry: LibraryEntry,
    copy: ProductCopy,
    language: ProductLanguage,
    onOpen: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().bookclubPress(role = Role.Button, onClick = onOpen)
            .padding(horizontal = BookclubSpace.cardPaddingLg, vertical = BookclubSpace.stackSm),
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BookclubCover(
            entry.book.title,
            entry.book.normalizedCoverUrl,
            width = BookclubCoverMetric.smallWidth,
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            Text(entry.book.title, style = BookclubThemeValues.type.bodyMedium, maxLines = 2)
            Text(
                entry.book.authorLine,
                style = BookclubThemeValues.type.labelSmall,
                color = BookclubThemeValues.colors.onSurfaceVariant,
                maxLines = 1,
            )
            LibraryStatus(entry, copy, language, compact = true)
        }
        Icon(
            Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            modifier = Modifier.size(BookclubIconSize.small),
            tint = BookclubThemeValues.colors.outline,
        )
    }
}

@Composable
private fun LibraryStatus(
    entry: LibraryEntry,
    copy: ProductCopy,
    language: ProductLanguage,
    compact: Boolean = false,
) {
    LibraryStatusSlot(compact = compact) {
        when {
            // A list row is read left to right, so its status has to hold its own line beside
            // a small cover. The two word states take the Badge — the one status mark this
            // system has — and a reading book keeps the measurable mint track, because a
            // fraction is a value and a badge cannot carry one. Tiles keep the inline mark
            // instead: their footer is a fixed single line so a grid of covers stays aligned.
            entry.isFinished -> if (compact) {
                BookclubStatusBadge(
                    label = copy.text("libraryFinishedBadge", language),
                    tone = BookclubStatusBadgeTone.Progress,
                    leadingIcon = Icons.Outlined.CheckCircle,
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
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
            }
            entry.currentRecord != null -> BookclubProgressBar(
                entry.fraction,
                if (compact) {
                    Modifier.widthIn(max = BookclubLibraryCardMetric.compactStatusMaxWidth).fillMaxWidth()
                } else {
                    Modifier.fillMaxWidth()
                },
            )
            compact -> BookclubStatusBadge(label = copy.text("bookStatusWantToRead", language))
            else -> Text(
                copy.text("bookStatusWantToRead", language),
                style = BookclubThemeValues.type.labelSmall,
                color = BookclubThemeValues.colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

/** Exact token line boxes keep every card row aligned regardless of rendered glyph count. */
@Composable
internal fun LibraryMetadataSlot(
    title: @Composable () -> Unit,
    author: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val titleHeight = with(density) {
        BookclubThemeValues.type.labelBold.lineHeight.toDp()
    } * BookclubLibraryCardMetric.titleLineCount
    val authorHeight = with(density) {
        BookclubThemeValues.type.labelSmall.lineHeight.toDp()
    } * BookclubLibraryCardMetric.authorLineCount

    Column(verticalArrangement = Arrangement.spacedBy(BookclubLibraryCardMetric.metadataGap)) {
        Box(
            modifier = Modifier.fillMaxWidth().height(titleHeight),
            contentAlignment = Alignment.TopStart,
        ) {
            title()
        }
        Box(
            modifier = Modifier.fillMaxWidth().height(authorHeight),
            contentAlignment = Alignment.TopStart,
        ) {
            author()
        }
    }
}

/** One resolved height for every status branch at the current Android font scale. */
@Composable
internal fun LibraryStatusSlot(
    compact: Boolean = false,
    content: @Composable () -> Unit,
) {
    val labelLineHeight = with(LocalDensity.current) {
        BookclubThemeValues.type.labelSmall.lineHeight.toDp()
    }
    Box(
        modifier = Modifier
            .then(
                if (compact) {
                    Modifier.heightIn(min = maxOf(BookclubLibraryCardMetric.footerBaseHeight, labelLineHeight))
                } else {
                    Modifier.height(maxOf(BookclubLibraryCardMetric.footerBaseHeight, labelLineHeight))
                },
            )
            .fillMaxWidth(),
        contentAlignment = Alignment.CenterStart,
    ) {
        content()
    }
}
