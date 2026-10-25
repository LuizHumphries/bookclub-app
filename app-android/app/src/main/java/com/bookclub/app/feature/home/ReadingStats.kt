package com.bookclub.app.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.testTag
import com.bookclub.app.app.AppTab
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.core.product.library.LibraryFilter
import com.bookclub.app.core.product.library.matches
import com.bookclub.app.ui.RecompositionProbe
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubStatStrip
import com.bookclub.app.ui.components.BookclubStatTileSpec
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ReadingStats(
    entries: List<LibraryBook>,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    RecompositionProbe("ReadingStats")
    val counts = HomeStatCounts(entries)
    fun filterTile(filter: LibraryFilter, value: Int, label: String, tag: String) = BookclubStatTileSpec(
        value = value,
        label = label,
        testTag = tag,
        hint = copy.text("homeStatsOpensLibrary", language, parameters = mapOf("label" to label)),
        onClick = { openLibraryOnFilter(actions, filter) },
    )
    BookclubCard {
        BookclubStatStrip(
            listOf(
                filterTile(LibraryFilter.OnTheGo, counts.onTheGo, copy.text("homeStatsReading", language), "home.stat.onTheGo"),
                filterTile(LibraryFilter.WantToRead, counts.wantToRead, copy.text("homeStatsWantToRead", language), "home.stat.wantToRead"),
                filterTile(LibraryFilter.Finished, counts.finished, copy.text("homeStatsFinished", language), "home.stat.finished"),
                BookclubStatTileSpec(
                    value = counts.pages,
                    label = copy.text("homeStatsPages", language),
                    testTag = "home.stat.pages",
                    ink = BookclubThemeValues.colors.tertiary,
                ),
            ),
        )
    }
}

/** A Home stat tile opens the Library on the filter that produced its count, even when that is empty. */
internal fun openLibraryOnFilter(actions: BookclubActions, filter: LibraryFilter) {
    actions.selectLibraryFilter(filter)
    actions.selectTab(AppTab.Library)
}
