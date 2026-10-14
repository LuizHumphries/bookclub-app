package com.bookclub.app.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.AppTab
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.core.product.library.LibraryFilter
import com.bookclub.app.feature.userbook.pageLine
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.RecompositionProbe
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubProgressDial
import com.bookclub.app.ui.components.BookclubSkeletonCircle
import com.bookclub.app.ui.components.BookclubSkeletonCover
import com.bookclub.app.ui.components.BookclubSkeletonLine
import com.bookclub.app.ui.components.BookclubStatStrip
import com.bookclub.app.ui.components.BookclubStatTileSpec
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubProgressBarMetric
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.core.product.library.matches

@Composable
internal fun HomeLoadingState(label: String) {
    val type = BookclubThemeValues.type
    Column(
        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackLg),
    ) {
        BookclubCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm), verticalAlignment = Alignment.Top) {
                repeat(4) {
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        BookclubSkeletonLine(type.headlineMedium, width = BookclubSpace.stackMd)
                        BookclubSkeletonLine(type.labelSmall)
                    }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubSkeletonLine(type.headlineLarge, width = BookclubSpace.s6 * 3)
            BookclubCard(contentPadding = BookclubSpace.zero, contentSpacing = BookclubSpace.zero) {
                Row(
                    Modifier.padding(BookclubSpace.cardPaddingLg),
                    horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
                    verticalAlignment = Alignment.Top,
                ) {
                    BookclubSkeletonCover(BookclubCoverMetric.heroWidth)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                        BookclubSkeletonLine(type.headlineSmall)
                        BookclubSkeletonLine(type.headlineSmall, width = BookclubSpace.s6 * 2)
                        BookclubSkeletonLine(type.bodyMedium)
                    }
                }
                BookclubDivider()
                Row(
                    Modifier.padding(horizontal = BookclubSpace.cardPaddingLg, vertical = BookclubSpace.stackSm),
                    horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                        BookclubSkeletonLine(type.headlineSmall)
                        BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6 * 2)
                    }
                    BookclubSkeletonCircle(BookclubSpace.readingDial)
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubSkeletonLine(type.headlineLarge, width = BookclubSpace.s6 * 2)
            BookclubCard(contentSpacing = BookclubSpace.stackMd) {
                Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.Top) {
                    BookclubSkeletonCircle(BookclubSpace.s6)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                        BookclubSkeletonLine(type.headlineSmall)
                        BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6 * 2)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.Top) {
                    BookclubSkeletonCover(BookclubCoverMetric.mediumWidth)
                    Column(Modifier.weight(1f).height(BookclubSpace.homeClubMinHeight), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                        BookclubSkeletonLine(type.bodyMedium)
                        BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6 * 2)
                        Spacer(Modifier.weight(1f))
                        BookclubSkeletonLine(type.labelSmall)
                        Box(Modifier.fillMaxWidth().height(BookclubProgressBarMetric.trackHeight).background(BookclubThemeValues.colors.surfaceContainerHigh, RoundedCornerShape(BookclubRadius.pill)))
                    }
                }
            }
        }
    }
}

@Composable
internal fun HomeStats(
    entries: List<LibraryEntry>,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    RecompositionProbe("HomeStats")
    val onTheGo = entries.count(LibraryFilter.OnTheGo::matches)
    val want = entries.count(LibraryFilter.WantToRead::matches)
    val finished = entries.count(LibraryFilter.Finished::matches)
    val pages = entries.sumOf { it.currentPage.coerceAtLeast(0) }
    fun filterTile(filter: LibraryFilter, value: Int, label: String, tag: String) = BookclubStatTileSpec(
        value = value,
        label = label,
        testTag = tag,
        hint = copy.text("homeStatsOpensLibrary", language, parameters = mapOf("label" to label)),
        onClick = { openLibraryOnFilter(actions, filter) },
    )
    BookclubCard {
        BookclubStatStrip(
            listOf(
                filterTile(LibraryFilter.OnTheGo, onTheGo, copy.text("homeStatsReading", language), "home.stat.onTheGo"),
                filterTile(LibraryFilter.WantToRead, want, copy.text("homeStatsWantToRead", language), "home.stat.wantToRead"),
                filterTile(LibraryFilter.Finished, finished, copy.text("homeStatsFinished", language), "home.stat.finished"),
                BookclubStatTileSpec(
                    value = pages,
                    label = copy.text("homeStatsPages", language),
                    testTag = "home.stat.pages",
                    ink = BookclubThemeValues.colors.tertiary,
                ),
            ),
        )
    }
}

/** A Home stat tile opens the Library on the filter that produced its count, even when that is empty. */
internal fun openLibraryOnFilter(actions: BookclubActions, filter: LibraryFilter) {
    actions.selectLibraryFilter(filter)
    actions.selectTab(AppTab.Library)
}

@Composable
internal fun HomeReadingCard(
    entry: LibraryEntry,
    copy: ProductCopy,
    language: ProductLanguage,
    errorMessage: String?,
    actions: BookclubActions,
) {
    val accent = BookclubThemeValues.accents.forKey(entry.book.title)
    val pressInteractionSource = remember { MutableInteractionSource() }
    BookclubCard(
        contentPadding = BookclubSpace.zero,
        contentSpacing = BookclubSpace.zero,
        pressInteractionSource = pressInteractionSource,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .bookclubPress(
                    role = Role.Button,
                    shape = RoundedCornerShape(
                        topStart = BookclubRadius.card,
                        topEnd = BookclubRadius.card,
                    ),
                    interactionSource = pressInteractionSource,
                    showIndication = false,
                ) { actions.openDetail(AppRoute.PersonalBook(entry.id)) }
                .padding(BookclubSpace.cardPaddingLg),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
            verticalAlignment = Alignment.Top,
        ) {
            BookclubCover(
                entry.book.title,
                entry.book.normalizedCoverUrl,
                width = BookclubCoverMetric.heroWidth,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                Text(entry.book.title, style = BookclubThemeValues.type.headlineSmall)
                Text(
                    entry.book.authorLine,
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(accent.fill.copy(alpha = BookclubThemeValues.colors.primaryTint16Opacity))
                .bookclubPress(
                    role = Role.Button,
                    shape = RoundedCornerShape(
                        bottomStart = BookclubRadius.card,
                        bottomEnd = BookclubRadius.card,
                    ),
                    interactionSource = pressInteractionSource,
                    showIndication = false,
                ) { actions.showSheet(ProductSheet.Page(entry.id)) }
                .padding(horizontal = BookclubSpace.cardPaddingLg, vertical = BookclubSpace.stackSm),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    copy.text(if (entry.currentRecord != null) "bookUpdatePrompt" else "bookStartPrompt", language),
                    style = BookclubThemeValues.type.headlineSmall,
                    color = accent.ink,
                )
                Text(
                    if (entry.currentRecord == null) {
                        copy.text(
                            "searchPageCount",
                            language,
                            parameters = mapOf("pages" to entry.pageCount.toString()),
                        )
                    } else {
                        pageLine(copy, language, entry.currentPage, entry.pageCount)
                    },
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
            BookclubProgressDial(
                fraction = entry.fraction,
                text = entry.currentRecord?.let { "${(entry.fraction * 100).toInt()}%" },
                diameter = BookclubSpace.readingDial,
            )
        }
        errorMessage?.let {
            BookclubNotice(it, isError = true)
        }
    }
}
