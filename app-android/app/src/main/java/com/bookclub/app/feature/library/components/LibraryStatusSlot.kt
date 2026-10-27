package com.bookclub.app.feature.library.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import com.bookclub.app.ui.theme.BookclubLibraryCardMetric
import com.bookclub.app.ui.theme.BookclubThemeValues

/** One resolved height for every status branch at the current Android font scale. */
@Composable
internal fun LibraryStatusSlot(
    compact: Boolean = false,
    content: @Composable () -> Unit,
) {
    val labelLineHeight = with(LocalDensity.current) {
        BookclubThemeValues.type.labelSmall.lineHeight.toDp()
    }
    Box(
        modifier = Modifier
            .then(
                if (compact) {
                    Modifier.heightIn(min = maxOf(BookclubLibraryCardMetric.footerBaseHeight, labelLineHeight))
                } else {
                    Modifier.height(maxOf(BookclubLibraryCardMetric.footerBaseHeight, labelLineHeight))
                },
            )
            .fillMaxWidth(),
        contentAlignment = Alignment.CenterStart,
    ) {
        content()
    }
}
