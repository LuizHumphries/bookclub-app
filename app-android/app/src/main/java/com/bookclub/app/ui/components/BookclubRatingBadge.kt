package com.bookclub.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** A non-interactive numeric rating badge with the sanctioned amber star icon. */
@Composable
fun BookclubRatingBadge(
    value: Double,
    modifier: Modifier = Modifier,
) {
    BookclubStatusBadge(
        label = formatRatingBadgeValue(value),
        modifier = modifier,
        tone = BookclubStatusBadgeTone.Rating,
    )
}

private fun formatRatingBadgeValue(value: Double): String = if (value % 1.0 == 0.0) {
    value.toInt().toString()
} else {
    String.format(java.util.Locale.getDefault(), "%.1f", value)
}
