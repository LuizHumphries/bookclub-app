package com.bookclub.app.feature.readinggoal.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.bookclub.app.ui.theme.BookclubReadingGoalRingMetric
import com.bookclub.app.ui.theme.BookclubThemeValues

/** Neutral primary-color progress ring; progress never changes color or signals loss. */
@Composable
internal fun ReadingGoalRing(
    fraction: Double,
    isCompact: Boolean = false,
    center: @Composable () -> Unit,
) {
    val diameter = if (isCompact) BookclubReadingGoalRingMetric.diameterCompact else BookclubReadingGoalRingMetric.diameter
    val stroke = if (isCompact) BookclubReadingGoalRingMetric.strokeCompact else BookclubReadingGoalRingMetric.stroke
    val colors = BookclubThemeValues.colors
    Box(Modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(diameter)) {
            val inset = stroke.toPx() / 2f
            drawArc(
                color = colors.surfaceContainerHigh,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                size = androidx.compose.ui.geometry.Size(size.width - stroke.toPx(), size.height - stroke.toPx()),
                style = Stroke(stroke.toPx()),
            )
            drawArc(
                color = colors.primary,
                startAngle = -90f,
                sweepAngle = (fraction.coerceIn(0.0, 1.0) * 360.0).toFloat(),
                useCenter = false,
                topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                size = androidx.compose.ui.geometry.Size(size.width - stroke.toPx(), size.height - stroke.toPx()),
                style = Stroke(stroke.toPx(), cap = StrokeCap.Round),
            )
        }
        center()
    }
}
