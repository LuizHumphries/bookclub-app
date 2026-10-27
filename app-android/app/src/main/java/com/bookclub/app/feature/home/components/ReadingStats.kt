package com.bookclub.app.feature.home.components

import com.bookclub.app.feature.home.*
import com.bookclub.app.feature.library.models.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.library.models.LibraryFilter
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubStatStrip
import com.bookclub.app.ui.components.BookclubStatTileSpec
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ReadingStats(
    store: com.bookclub.app.feature.library.store.LibraryStore,
    copy: BookclubCopy,
    onOpenLibrary: (LibraryFilter) -> Unit,
) {
    val library by store.state.collectAsState()
    val counts = HomeStatCounts(library.books)
    fun filterTile(filter: LibraryFilter, value: Int, label: String, tag: String) = BookclubStatTileSpec(
        value = value.toLong(),
        label = label,
        testTag = tag,
        hint = copy.text("homeStatsOpensLibrary", parameters = mapOf("label" to label)),
        onClick = { onOpenLibrary(filter) },
    )
    BookclubCard(contentPadding = com.bookclub.app.ui.theme.BookclubSpace.cardPaddingLg) {
        BookclubStatStrip(
            listOf(
                filterTile(LibraryFilter.OnTheGo, counts.onTheGo, copy.text("homeStatsReading"), "home.stat.onTheGo"),
                filterTile(LibraryFilter.WantToRead, counts.wantToRead, copy.text("homeStatsWantToRead"), "home.stat.wantToRead"),
                filterTile(LibraryFilter.Finished, counts.finished, copy.text("homeStatsFinished"), "home.stat.finished"),
                BookclubStatTileSpec(
                    value = counts.pages,
                    label = copy.text("homeStatsPages"),
                    testTag = "home.stat.pages",
                    ink = BookclubThemeValues.colors.tertiary,
                ),
            ),
        )
    }
}

