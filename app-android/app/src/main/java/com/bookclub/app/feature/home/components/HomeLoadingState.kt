package com.bookclub.app.feature.home.components

import com.bookclub.app.feature.home.*
import androidx.compose.foundation.background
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.components.BookclubSkeletonCircle
import com.bookclub.app.ui.components.BookclubSkeletonCover
import com.bookclub.app.ui.components.BookclubSkeletonLine
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubProgressBarMetric
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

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
