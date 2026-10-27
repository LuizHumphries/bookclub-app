package com.bookclub.app.feature.clubs.detail.components

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.BookclubCopy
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
    memberCount: Int, bookCount: Int, pageCount: Long, dayCount: Int, copy: BookclubCopy,
    onOpenMembers: () -> Unit, onOpenBooks: () -> Unit,
) {
    BookclubCard(contentPadding = BookclubSpace.cardPadding) {
        BookclubStatStrip(
            listOf(
                BookclubStatTileSpec(
                    value = memberCount.toLong(),
                    label = copy.text("clubStatsMembers"),
                    testTag = "club.stat.members",
                    hint = copy.text("clubStatsOpensMembers"),
                    onClick = onOpenMembers,
                ),
                BookclubStatTileSpec(
                    value = bookCount.toLong(),
                    label = copy.text("clubStatsBooks"),
                    testTag = "club.stat.books",
                    hint = copy.text("clubStatsOpensBooks"),
                    onClick = onOpenBooks,
                ),
                BookclubStatTileSpec(
                    value = pageCount,
                    label = copy.text("clubStatsPages"),
                    testTag = "club.stat.pages",
                    ink = BookclubThemeValues.colors.tertiary,
                ),
                BookclubStatTileSpec(
                    value = dayCount.toLong(),
                    label = copy.text("clubStatsDays"),
                    testTag = "club.stat.days",
                ),
            ),
        )
    }
}
