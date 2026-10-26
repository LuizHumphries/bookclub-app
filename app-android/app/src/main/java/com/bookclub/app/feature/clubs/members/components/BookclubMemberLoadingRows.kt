package com.bookclub.app.feature.clubs.members.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.components.BookclubSkeletonCircle
import com.bookclub.app.ui.components.BookclubSkeletonLine
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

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
