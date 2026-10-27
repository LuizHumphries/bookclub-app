package com.bookclub.app.feature.sharedreading.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.bookclub.app.ui.theme.BookclubThemeValues

internal enum class SharedReadingChoiceTone {
    Existing,
    New;

    val hasOutline get() = this == New

    val fill: Color
        @Composable get() = when (this) {
            Existing -> BookclubThemeValues.colors.primaryFixed
            New -> BookclubThemeValues.colors.surfaceContainerLow
        }

    val title: Color
        @Composable get() = when (this) {
            Existing -> BookclubThemeValues.colors.onPrimaryFixedVariant
            New -> BookclubThemeValues.colors.primary
        }

    val detail: Color
        @Composable get() = when (this) {
            Existing -> BookclubThemeValues.colors.onPrimaryFixedVariant
            New -> BookclubThemeValues.colors.onSurfaceVariant
        }
}
