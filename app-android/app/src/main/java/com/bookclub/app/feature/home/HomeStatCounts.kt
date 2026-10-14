package com.bookclub.app.feature.home

import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.core.product.library.LibraryFilter
import com.bookclub.app.core.product.library.matches

internal data class HomeStatCounts(val onTheGo: Int, val wantToRead: Int, val finished: Int, val pages: Int) {
    constructor(entries: List<LibraryEntry>) : this(
        onTheGo = entries.count(LibraryFilter.OnTheGo::matches),
        wantToRead = entries.count(LibraryFilter.WantToRead::matches),
        finished = entries.count(LibraryFilter.Finished::matches),
        pages = entries.sumOf { it.currentPage.coerceAtLeast(0) },
    )
}
