package com.bookclub.app.feature.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.components.BookclubSkeletonCover
import com.bookclub.app.ui.components.BookclubSkeletonLine
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubLibraryCardMetric
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun LibraryLoadingState(label: String, showsGrid: Boolean = true) {
    val type = BookclubThemeValues.type
    Column(
        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            repeat(3) {
                Box(Modifier.weight(1f).height(BookclubSpace.minimumTouchTarget).background(BookclubThemeValues.colors.surfaceContainerHigh, RoundedCornerShape(BookclubRadius.pill)))
            }
        }
        if (showsGrid) {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubLibraryCardMetric.gridGap)) {
                repeat(2) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BookclubLibraryCardMetric.gridGap), verticalAlignment = Alignment.Top) {
                        repeat(BookclubLibraryCardMetric.gridColumnCount) {
                            Column(
                                Modifier.weight(1f).background(BookclubThemeValues.colors.surfaceContainerLowest, RoundedCornerShape(BookclubRadius.card)).padding(BookclubLibraryCardMetric.cardInset),
                                verticalArrangement = Arrangement.spacedBy(BookclubLibraryCardMetric.contentGap),
                            ) {
                                Box(Modifier.fillMaxWidth().padding(horizontal = BookclubLibraryCardMetric.coverInlineInset).aspectRatio(BookclubCoverMetric.widthToHeightRatio).background(BookclubThemeValues.colors.surfaceContainerHigh, RoundedCornerShape(BookclubRadius.cover)))
                                LibraryMetadataSlot(
                                    title = {
                                        Column {
                                            repeat(BookclubLibraryCardMetric.titleLineCount) {
                                                BookclubSkeletonLine(type.labelBold)
                                            }
                                        }
                                    },
                                    author = {
                                        BookclubSkeletonLine(
                                            type.labelSmall,
                                            width = BookclubSpace.s6 * 2,
                                        )
                                    },
                                )
                                LibraryStatusSlot {
                                    BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            BookclubCard(contentPadding = BookclubSpace.zero, contentSpacing = BookclubSpace.zero) {
                repeat(4) { index ->
                    Row(
                        Modifier.padding(horizontal = BookclubSpace.cardPaddingLg, vertical = BookclubSpace.stackSm),
                        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BookclubSkeletonCover()
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                            BookclubSkeletonLine(type.bodyMedium)
                            BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6 * 2)
                            BookclubSkeletonLine(type.labelSmall, width = BookclubLibraryCardMetric.compactStatusMaxWidth)
                        }
                        BookclubSkeletonLine(type.labelSmall, width = BookclubIconSize.small)
                    }
                    if (index < 3) BookclubDivider()
                }
            }
        }
    }
}
