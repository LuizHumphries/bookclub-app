package com.bookclub.app.feature.clubs.vault

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubVaultVerdictLoading() {
    val type = BookclubThemeValues.type
    BookclubCard(contentSpacing = BookclubSpace.stackMd) {
        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm), verticalAlignment = Alignment.Bottom) {
            BookclubSkeletonLine(type.displayLarge, width = BookclubSpace.s6)
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6)
                BookclubSkeletonLine(type.labelBold, width = BookclubSpace.s6 * 2)
            }
        }
        BookclubSkeletonLine(type.headlineSmall)
    }
}
