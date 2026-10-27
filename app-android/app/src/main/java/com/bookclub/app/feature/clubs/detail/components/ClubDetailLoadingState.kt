package com.bookclub.app.feature.clubs.detail.components

import com.bookclub.app.feature.clubs.members.components.BookclubMemberLoadingRows
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.feature.sharedreading.components.SharedReadingBooksLoadingCard
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubSkeletonCircle
import com.bookclub.app.ui.components.BookclubSkeletonLine
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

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
