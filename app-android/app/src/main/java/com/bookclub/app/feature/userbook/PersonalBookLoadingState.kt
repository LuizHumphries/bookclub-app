package com.bookclub.app.feature.userbook

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubSkeletonCircle
import com.bookclub.app.ui.components.BookclubSkeletonCover
import com.bookclub.app.ui.components.BookclubSkeletonLine
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun PersonalBookLoadingState(label: String) {
    val type = BookclubThemeValues.type
    Column(
        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackLg),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd), verticalAlignment = Alignment.Top) {
            BookclubSkeletonCover(BookclubCoverMetric.largeWidth)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                BookclubSkeletonLine(type.headlineMedium)
                BookclubSkeletonLine(type.headlineMedium)
                BookclubSkeletonLine(type.bodyMedium)
                BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6 * 2)
                Box(Modifier.size(width = BookclubSpace.s6 * 2, height = BookclubSpace.badgeHeight).background(BookclubThemeValues.colors.surfaceContainerHigh, RoundedCornerShape(BookclubRadius.pill)))
            }
        }
        BookclubCard(contentPadding = BookclubSpace.cardPadding) {
            Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.CenterVertically) {
                BookclubSkeletonCircle(BookclubSpace.readingDial)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                    BookclubSkeletonLine(type.headlineSmall)
                    BookclubSkeletonLine(type.bodyMedium, width = BookclubSpace.s6 * 2)
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubSkeletonLine(type.headlineLarge, width = BookclubSpace.s6 * 3)
            Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                repeat(5) {
                    Box(Modifier.size(BookclubSpace.minimumTouchTarget).background(BookclubThemeValues.colors.surfaceContainerHigh, RoundedCornerShape(BookclubRadius.small)))
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubSkeletonLine(type.headlineLarge, width = BookclubSpace.s6 * 2)
            BookclubCard(contentPadding = BookclubSpace.cardPadding) {
                BookclubSkeletonLine(type.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm), verticalAlignment = Alignment.CenterVertically) {
                    BookclubSkeletonLine(type.bodyMedium, Modifier.weight(1f))
                    BookclubSkeletonCircle(BookclubSpace.minimumTouchTarget)
                }
            }
        }
    }
}
