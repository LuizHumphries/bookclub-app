package com.bookclub.app.feature.clubs.invitations.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.components.BookclubSkeletonLine
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubInvitationsLoadingState(label: String) {
    val type = BookclubThemeValues.type
    BookclubCard(
        modifier = Modifier.clearAndSetSemantics { contentDescription = label },
        contentPadding = BookclubSpace.zero,
        contentSpacing = BookclubSpace.zero,
    ) {
        repeat(3) { index ->
            Column(Modifier.fillMaxWidth().padding(BookclubSpace.cardPadding), verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                Box(Modifier.size(width = BookclubSpace.s6 * 2, height = BookclubSpace.badgeHeight).background(BookclubThemeValues.colors.surfaceContainerHigh, RoundedCornerShape(BookclubRadius.pill)))
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                    BookclubSkeletonLine(type.bodyMedium)
                    BookclubSkeletonLine(type.labelBold, width = BookclubSpace.s6 * 3)
                }
                Box(Modifier.heightIn(min = BookclubSpace.tapTarget), contentAlignment = Alignment.CenterStart) {
                    BookclubSkeletonLine(type.labelBold, width = BookclubSpace.s6 * 2)
                }
            }
            if (index < 2) BookclubDivider()
        }
    }
}
