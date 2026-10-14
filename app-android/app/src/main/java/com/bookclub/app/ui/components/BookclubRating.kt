package com.bookclub.app.ui.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.StarHalf
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import kotlin.math.roundToInt

@Composable
fun BookclubRating(
    value: Double?,
    accessibilityValue: String,
    onChange: ((Double?) -> Unit)? = null,
) {
    val displayValue = value ?: 0.0
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics {
                contentDescription = accessibilityValue
                stateDescription = value?.let(::formatRatingValue).orEmpty()
                if (onChange != null) {
                    progressBarRangeInfo = ProgressBarRangeInfo(displayValue.toFloat(), 0f..5f, 9)
                    setProgress { requested ->
                        val next = (requested * 2f).roundToInt().coerceIn(0, 10) / 2.0
                        onChange(if (next == 0.0) null else next)
                        true
                    }
                }
            },
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        (1..5).forEach { star ->
            val fill = (displayValue - (star - 1)).coerceIn(0.0, 1.0)
            val touch = if (onChange == null) Modifier else Modifier.pointerInput(value, star) {
                detectTapGestures { offset ->
                    val next = star.toDouble() - if (offset.x < size.width / 2f) 0.5 else 0.0
                    onChange(if (value == next) null else next)
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(BookclubSpace.minimumTouchTarget)
                    .then(touch),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    when {
                        fill >= 1.0 -> Icons.Filled.Star
                        fill >= 0.5 -> Icons.AutoMirrored.Filled.StarHalf
                        else -> Icons.Outlined.StarOutline
                    },
                    contentDescription = null,
                    tint = if (fill > 0.0) gradeColor(star)
                        else BookclubThemeValues.colors.outlineVariant,
                    modifier = Modifier.size(BookclubIconSize.rating),
                )
            }
        }
    }
}

@Composable
internal fun gradeColor(star: Int): Color = when (star) {
    1 -> BookclubThemeValues.grades.one
    2 -> BookclubThemeValues.grades.two
    3 -> BookclubThemeValues.grades.three
    4 -> BookclubThemeValues.grades.four
    else -> BookclubThemeValues.grades.goldDeep
}

private fun formatRatingValue(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
