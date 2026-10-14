package com.bookclub.app.ui

import com.bookclub.app.ui.components.BookclubSkeletonCircle
import com.bookclub.app.ui.components.BookclubSkeletonCover
import com.bookclub.app.ui.components.BookclubSkeletonLine
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubSelectedBook
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.feature.sharedreading.SharedReadingBlendedCover

@Composable
internal fun ClubsLoadingState(label: String) {
    val type = BookclubThemeValues.type
    Column(
        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
    ) {
        repeat(3) {
            BookclubCard(contentPadding = BookclubSpace.cardPadding) {
                Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.Top) {
                    BookclubSkeletonCover()
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                        BookclubSkeletonLine(type.headlineSmall)
                        BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6 * 2)
                        BookclubSkeletonLine(type.bodyMedium, Modifier.padding(top = BookclubSpace.s1))
                    }
                }
            }
        }
    }
}

@Composable
internal fun SharedReadingBooksLoadingCard(label: String) {
    val type = BookclubThemeValues.type
    val largeText = LocalDensity.current.fontScale >= BookclubLayout.accessibilityStackFontScale
    BookclubCard(
        modifier = Modifier.clearAndSetSemantics { contentDescription = label },
        contentPadding = BookclubSpace.zero,
        contentSpacing = BookclubSpace.zero,
    ) {
        if (largeText) {
            SharedReadingLoadingDetails(
                Modifier.padding(horizontal = BookclubSpace.cardPaddingLg, vertical = BookclubSpace.cardPadding),
            )
            SharedReadingBlendedCover(null, Modifier.fillMaxWidth().height(BookclubSelectedBook.accessibleCoverHeight))
        } else {
            Box(Modifier.fillMaxWidth()) {
                SharedReadingBlendedCover(null, Modifier.matchParentSize())
                SharedReadingLoadingDetails(
                    Modifier.fillMaxWidth().padding(
                        start = BookclubSpace.cardPaddingLg,
                        end = BookclubSelectedBook.textTrailingInset,
                        top = BookclubSpace.cardPadding,
                        bottom = BookclubSpace.cardPadding,
                    ),
                )
            }
        }
        BookclubDivider()
        val footer = Modifier.fillMaxWidth().heightIn(min = BookclubSpace.minimumTouchTarget)
            .padding(horizontal = BookclubSpace.cardPaddingLg, vertical = BookclubSpace.s1)
        if (largeText) {
            Column(footer, verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6)
                BookclubSkeletonLine(type.labelBold, width = BookclubSpace.s6 * 3)
            }
        } else {
            Row(footer, horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6)
                BookclubSkeletonLine(type.labelBold, width = BookclubSpace.s6 * 3)
            }
        }
    }
}

@Composable
internal fun SharedReadingLoadingDetails(modifier: Modifier) {
    val type = BookclubThemeValues.type
    Column(modifier, verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
        Column {
            BookclubSkeletonLine(type.headlineLarge)
            BookclubSkeletonLine(type.headlineLarge)
        }
        BookclubSkeletonLine(type.bodyMedium, width = BookclubSpace.s6 * 2)
        BookclubSkeletonLine(type.labelSmall)
    }
}

@Composable
internal fun ClubDetailLoadingState(label: String) {
    val type = BookclubThemeValues.type
    Column(
        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackLg),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                BookclubSkeletonCircle(BookclubSpace.clubMarkLarge)
                BookclubSkeletonLine(type.headlineLarge, width = BookclubSpace.s6 * 4)
                BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6 * 3)
                BookclubSkeletonLine(type.bodyMedium, Modifier.padding(top = BookclubSpace.s1))
            }
            BookclubCard(contentPadding = BookclubSpace.cardPadding) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm), verticalAlignment = Alignment.Top) {
                    repeat(4) {
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            BookclubSkeletonLine(type.headlineMedium, width = BookclubSpace.stackMd)
                            BookclubSkeletonLine(type.labelSmall)
                        }
                    }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubSkeletonLine(type.headlineLarge, width = BookclubSpace.s6 * 2)
            SharedReadingBooksLoadingCard(label)
        }
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubSkeletonLine(type.headlineLarge, width = BookclubSpace.s6 * 4)
            BookclubMemberLoadingRows()
        }
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubSkeletonLine(type.headlineLarge, width = BookclubSpace.s6 * 3)
            BookclubMemberLoadingRows()
        }
    }
}

@Composable
internal fun BookclubMemberLoadingRows() {
    val type = BookclubThemeValues.type
    BookclubCard(contentPadding = BookclubSpace.zero, contentSpacing = BookclubSpace.zero) {
        repeat(3) { index ->
            Row(
                Modifier.padding(horizontal = BookclubSpace.cardPaddingLg, vertical = BookclubSpace.stackSm),
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BookclubSkeletonCircle()
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                    BookclubSkeletonLine(type.bodyMedium)
                    BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6 * 2)
                }
                BookclubSkeletonLine(type.labelBold, width = BookclubSpace.stackMd)
            }
            if (index < 2) BookclubDivider()
        }
    }
}

@Composable
internal fun OwnershipTransferLoadingState(label: String) {
    val type = BookclubThemeValues.type
    BookclubCard(
        modifier = Modifier.clearAndSetSemantics { contentDescription = label },
        contentPadding = BookclubSpace.zero,
        contentSpacing = BookclubSpace.zero,
    ) {
        repeat(3) { index ->
            Row(
                Modifier.padding(horizontal = BookclubSpace.cardPadding, vertical = BookclubSpace.stackSm),
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BookclubSkeletonCircle()
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                    BookclubSkeletonLine(type.bodyLarge)
                    BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6 * 2)
                }
                BookclubSkeletonCircle(BookclubIconSize.medium)
            }
            if (index < 2) BookclubDivider()
        }
    }
}
