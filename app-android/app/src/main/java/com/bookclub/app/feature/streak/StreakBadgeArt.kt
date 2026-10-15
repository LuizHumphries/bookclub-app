package com.bookclub.app.feature.streak

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bookclub.app.ui.components.ScaleToFitText
import com.bookclub.app.ui.theme.BookclubFlameTierColor
import com.bookclub.app.ui.theme.BookclubFlameTiers
import com.bookclub.app.ui.theme.BookclubThemeValues

/**
 * Vector medallion for streak badges (no raster art), from `components.streakCalendar.badgeMedallion`:
 * a tier-coloured ring, a flame that grows with the milestone, and the day count.
 */
@Composable
internal fun StreakBadgeArt(days: Int, size: Dp, alpha: Float) {
    val c = BookclubFlameTierColor
    val tint = BookclubFlameTiers.style(BookclubFlameTiers.tierForMilestone(days), BookclubThemeValues.isDarkTheme).color
        ?: BookclubThemeValues.colors.primary
    val ringWidth = maxOf(size * c.medallionBorderWidthRatio, c.medallionMinBorderWidthDp.dp)
    val numberSize = with(LocalDensity.current) { (size * c.medallionNumberSizeRatio).toSp() }
    Box(
        Modifier
            .size(size)
            .background(BookclubThemeValues.colors.primaryFixed, androidx.compose.foundation.shape.CircleShape)
            .border(ringWidth, tint.copy(alpha = alpha), androidx.compose.foundation.shape.CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(size * c.medallionSpacingRatio)) {
            Icon(
                Icons.Outlined.LocalFireDepartment,
                contentDescription = null,
                tint = tint.copy(alpha = alpha),
                modifier = Modifier.size(size * c.medallionFlameSizeRatio),
            )
            ScaleToFitText(
                days.toString(),
                style = BookclubThemeValues.type.labelBold.copy(fontSize = numberSize, fontWeight = FontWeight.Bold),
                color = BookclubThemeValues.colors.onSurface.copy(alpha = alpha),
                minScale = c.medallionNumberMinScale,
            )
        }
    }
}
