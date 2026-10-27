package com.bookclub.app.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun BookclubCompletionStatsRow(
    stats: BookclubCompletionStats,
    pagesLabel: String,
    daysLabel: String,
    streakLabel: String,
) {
    BookclubStatStrip(
        modifier = Modifier.padding(top = BookclubSpace.s3),
        tiles = listOfNotNull(
            BookclubStatTileSpec(
                stats.pagesRead,
                pagesLabel,
                "completion.stat.pages",
                ink = BookclubThemeValues.colors.tertiary,
            ),
            stats.durationDays?.let { BookclubStatTileSpec(it.toLong(), daysLabel, "completion.stat.days") },
            stats.dayStreak?.let { BookclubStatTileSpec(it.toLong(), streakLabel, "completion.stat.streak") },
        ),
    )
}
