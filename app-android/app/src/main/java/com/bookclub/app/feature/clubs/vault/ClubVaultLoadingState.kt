package com.bookclub.app.feature.clubs.vault

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubVaultLoadingState(label: String) {
    val type = BookclubThemeValues.type
    Column(
        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackLg),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd), verticalAlignment = Alignment.Top) {
            BookclubSkeletonCover(BookclubCoverMetric.heroWidth)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                BookclubSkeletonLine(type.headlineMedium)
                BookclubSkeletonLine(type.headlineMedium)
                BookclubSkeletonLine(type.bodyMedium, width = BookclubSpace.s6 * 2)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubSkeletonLine(type.headlineLarge, width = BookclubSpace.s6 * 3)
            ClubVaultVerdictLoading()
        }
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubSkeletonLine(type.headlineLarge, width = BookclubSpace.s6 * 4)
            ClubVaultLoadingRows(label)
        }
    }
}
