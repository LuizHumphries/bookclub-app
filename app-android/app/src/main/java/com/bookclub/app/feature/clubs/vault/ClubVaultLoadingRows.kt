package com.bookclub.app.feature.clubs.vault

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
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubVaultLoadingRows(label: String) {
    val type = BookclubThemeValues.type
    Column(
        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
    ) {
        repeat(2) {
            BookclubCard(contentPadding = BookclubSpace.cardPadding) {
                Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm), verticalAlignment = Alignment.CenterVertically) {
                    BookclubSkeletonCircle()
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                        BookclubSkeletonLine(type.bodyMedium)
                        BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6 * 2)
                    }
                    BookclubSkeletonLine(type.headlineSmall, width = BookclubSpace.stackMd)
                }
                Column(Modifier.padding(BookclubSpace.stackSm)) {
                    BookclubSkeletonLine(type.bodyLarge)
                    BookclubSkeletonLine(type.bodyLarge)
                }
            }
        }
    }
}
