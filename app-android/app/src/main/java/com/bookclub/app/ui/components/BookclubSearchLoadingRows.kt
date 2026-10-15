package com.bookclub.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
fun BookclubSearchLoadingRows(label: String, showsDetails: Boolean = true) {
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
                        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm), verticalAlignment = Alignment.Top) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                                BookclubSkeletonLine(type.headlineSmall)
                                BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6 * 2)
                                if (showsDetails) BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6)
                            }
                            if (showsDetails) {
                                Box(Modifier.size(BookclubSpace.minimumTouchTarget), contentAlignment = Alignment.Center) {
                                    BookclubSkeletonCircle(BookclubIconSize.medium)
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth().padding(top = if (showsDetails) BookclubSpace.zero else BookclubSpace.s1)) {
                            if (showsDetails) Spacer(Modifier.weight(1f))
                            Box(
                                Modifier.size(width = BookclubSpace.s6 * 2, height = BookclubSpace.controlHeightSm)
                                    .background(BookclubThemeValues.colors.surfaceContainerHigh, RoundedCornerShape(BookclubRadius.pill))
                            )
                        }
                    }
                }
            }
        }
    }
}
