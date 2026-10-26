package com.bookclub.app.feature.search

import com.bookclub.app.feature.search.models.BookSearchItem
import com.bookclub.app.feature.library.models.LibraryBook

internal fun isOwned(item: BookSearchItem, entries: List<LibraryBook>): Boolean = entries.any { entry ->
    item.source.rawValue == entry.book.source &&
        (item.bookID?.let { it == entry.book.id } == true ||
            (!item.externalId.isNullOrBlank() && item.externalId == entry.book.externalId))
}
