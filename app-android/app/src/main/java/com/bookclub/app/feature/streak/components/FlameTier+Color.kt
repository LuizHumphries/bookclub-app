package com.bookclub.app.feature.streak.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.bookclub.app.feature.streak.models.FlameTier
import com.bookclub.app.ui.theme.*

val FlameTier.color: Color
    @Composable get() = if (this == FlameTier.None) BookclubThemeValues.colors.outlineVariant
        else BookclubFlameTiers.style(this, BookclubThemeValues.isDarkTheme).color ?: BookclubThemeValues.colors.outlineVariant
