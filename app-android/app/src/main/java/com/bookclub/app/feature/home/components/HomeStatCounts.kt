package com.bookclub.app.feature.home.components

import com.bookclub.app.feature.home.*
import com.bookclub.app.feature.library.models.*
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.library.models.LibraryFilter

internal data class HomeStatCounts(val onTheGo: Int, val wantToRead: Int, val finished: Int, val pages: Long) {
    constructor(books: List<LibraryBook>) : this(
        onTheGo = books.count(LibraryFilter.OnTheGo::matches),
        wantToRead = books.count(LibraryFilter.WantToRead::matches),
        finished = books.count(LibraryFilter.Finished::matches),
        pages = books.sumOf { it.currentPage.coerceAtLeast(0) },
    )
}
