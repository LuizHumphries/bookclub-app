package com.bookclub.app.feature.streak.components

import com.bookclub.app.feature.streak.*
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
internal object StreakBadgeArt {
    val milestones = listOf(3, 5, 7, 14, 21, 30, 50, 100, 200, 365)
    fun days(id: String): Int? = id.takeIf { it.startsWith("streak_days_") }?.removePrefix("streak_days_")?.toIntOrNull()
    fun handles(id: String): Boolean = days(id) != null

    @Composable
    operator fun invoke(id: String, modifier: Modifier = Modifier) {
        androidx.compose.foundation.layout.BoxWithConstraints(modifier) {
            val size = minOf(maxWidth, maxHeight)
            val count = days(id) ?: 0
            val metrics = BookclubFlameTierColor
            val tint = BookclubFlameTiers.style(BookclubFlameTiers.tierForMilestone(count), BookclubThemeValues.isDarkTheme).color
                ?: BookclubThemeValues.colors.primary
            val ringWidth = maxOf(size * metrics.medallionBorderWidthRatio, metrics.medallionMinBorderWidthDp.dp)
            val numberSize = with(LocalDensity.current) { (size * metrics.medallionNumberSizeRatio).toSp() }
            Box(Modifier.size(size).background(BookclubThemeValues.colors.primaryFixed, androidx.compose.foundation.shape.CircleShape)
                .border(ringWidth, tint, androidx.compose.foundation.shape.CircleShape), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(size * metrics.medallionSpacingRatio)) {
                    Icon(Icons.Outlined.LocalFireDepartment, null, Modifier.size(size * metrics.medallionFlameSizeRatio), tint = tint)
                    ScaleToFitText(count.toString(),
                        style = BookclubThemeValues.type.labelBold.copy(fontSize = numberSize, fontWeight = FontWeight.Bold),
                        color = BookclubThemeValues.colors.onSurface, minScale = metrics.medallionNumberMinScale)
                }
            }
        }
    }
}
