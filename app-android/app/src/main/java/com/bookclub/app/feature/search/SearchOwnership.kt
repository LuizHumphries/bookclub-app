package com.bookclub.app.feature.search

import com.bookclub.app.core.product.catalog.SearchBook
import com.bookclub.app.core.product.library.LibraryEntry

internal fun isOwned(item: SearchBook, entries: List<LibraryEntry>): Boolean = entries.any { entry ->
    item.source == entry.book.source &&
        (item.bookId?.let { it == entry.book.id } == true ||
            (!item.externalId.isNullOrBlank() && item.externalId == entry.book.externalId))
}
