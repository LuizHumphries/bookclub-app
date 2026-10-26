package com.bookclub.app.feature.badges.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.bookclub.app.feature.badges.models.BadgeDisplayState
import com.bookclub.app.ui.theme.BookclubThemeValues

internal val BadgeDisplayState.icon: ImageVector get() = when (this) {
    BadgeDisplayState.Earned -> Icons.Outlined.CheckCircle
    BadgeDisplayState.InProgress -> Icons.Outlined.BarChart
    BadgeDisplayState.Locked -> Icons.Outlined.Lock
}
internal val BadgeDisplayState.color: Color
    @Composable get() = when (this) {
        BadgeDisplayState.Earned -> BookclubThemeValues.colors.tertiary
        BadgeDisplayState.InProgress -> BookclubThemeValues.colors.primary
        BadgeDisplayState.Locked -> BookclubThemeValues.colors.onSurfaceVariant
    }
