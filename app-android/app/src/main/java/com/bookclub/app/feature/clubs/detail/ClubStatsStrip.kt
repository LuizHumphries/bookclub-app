package com.bookclub.app.feature.clubs.detail

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubSnapshot
import com.bookclub.app.feature.sharedreading.*
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubStatStrip
import com.bookclub.app.ui.components.BookclubStatTileSpec
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
internal fun ClubStatsStrip(
    snapshot: ClubSnapshot,
    copy: ProductCopy,
    language: ProductLanguage,
    onOpenMembers: () -> Unit,
    onOpenBooks: () -> Unit,
) {
    val pages = snapshot.readings.filter { it.outcome != "withdrawn" }.sumOf { it.trackedPages ?: 0 }
    val days = snapshot.club.createdAt?.let { runCatching { Instant.parse(it) }.getOrNull() }
        ?.let { Duration.between(it.atZone(ZoneId.systemDefault()).toLocalDate().atStartOfDay(), LocalDate.now().atStartOfDay()).toDays().toInt() + 1 }
        ?.coerceAtLeast(1) ?: 1
    BookclubCard(contentPadding = BookclubSpace.cardPadding) {
        BookclubStatStrip(
            listOf(
                BookclubStatTileSpec(
                    value = snapshot.memberships.count { it.state == "active" },
                    label = copy.text("clubStatsMembers", language),
                    testTag = "club.stat.members",
                    hint = copy.text("clubStatsOpensMembers", language),
                    onClick = onOpenMembers,
                ),
                BookclubStatTileSpec(
                    value = snapshot.books.size,
                    label = copy.text("clubStatsBooks", language),
                    testTag = "club.stat.books",
                    hint = copy.text("clubStatsOpensBooks", language),
                    onClick = onOpenBooks,
                ),
                BookclubStatTileSpec(
                    value = pages,
                    label = copy.text("clubStatsPages", language),
                    testTag = "club.stat.pages",
                    ink = BookclubThemeValues.colors.tertiary,
                ),
                BookclubStatTileSpec(
                    value = days,
                    label = copy.text("clubStatsDays", language),
                    testTag = "club.stat.days",
                ),
            ),
        )
    }
}
