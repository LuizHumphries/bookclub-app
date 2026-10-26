package com.bookclub.app.feature.library.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import com.bookclub.app.ui.theme.BookclubLibraryCardMetric
import com.bookclub.app.ui.theme.BookclubThemeValues

/** Exact token line boxes keep every card row aligned regardless of rendered glyph count. */
@Composable
internal fun LibraryMetadataSlot(
    title: @Composable () -> Unit,
    author: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val titleHeight = with(density) {
        BookclubThemeValues.type.labelBold.lineHeight.toDp()
    } * BookclubLibraryCardMetric.titleLineCount
    val authorHeight = with(density) {
        BookclubThemeValues.type.labelSmall.lineHeight.toDp()
    } * BookclubLibraryCardMetric.authorLineCount

    Column(verticalArrangement = Arrangement.spacedBy(BookclubLibraryCardMetric.metadataGap)) {
        Box(
            modifier = Modifier.fillMaxWidth().height(titleHeight),
            contentAlignment = Alignment.TopStart,
        ) {
            title()
        }
        Box(
            modifier = Modifier.fillMaxWidth().height(authorHeight),
            contentAlignment = Alignment.TopStart,
        ) {
            author()
        }
    }
}
