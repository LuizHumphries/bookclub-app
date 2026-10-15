package com.bookclub.app.feature.sharedreading.components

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
import com.bookclub.app.feature.sharedreading.components.SharedReadingBlendedCover
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.components.BookclubSkeletonLine
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubSelectedBook
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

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
