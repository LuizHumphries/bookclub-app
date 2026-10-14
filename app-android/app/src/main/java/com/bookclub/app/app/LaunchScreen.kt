package com.bookclub.app.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.feature.auth.BookclubHeroArtwork
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun LaunchScreen(state: BookclubUiState, copy: ProductCopy) {
    val colors = BookclubThemeValues.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface),
    ) {
        BookclubHeroArtwork(BookclubLayout.launchHeroFraction)
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .safeDrawingPadding()
                .padding(horizontal = BookclubSpace.containerMargin)
                .padding(bottom = BookclubSpace.s6),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                Text(
                    copy.text("launchTitle", state.language),
                    style = BookclubThemeValues.type.displayLarge,
                    color = colors.onSurface,
                )
                Text(
                    copy.text("launchSubtitle", state.language),
                    style = BookclubThemeValues.type.bodyLarge,
                    color = colors.onSurfaceVariant,
                )
            }
            CircularProgressIndicator(
                modifier = Modifier.size(BookclubIconSize.extraLarge),
                color = colors.primary,
                strokeWidth = BookclubRadius.ghostBorder,
            )
        }
    }
}
