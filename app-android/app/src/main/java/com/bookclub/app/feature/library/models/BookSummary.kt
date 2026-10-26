package com.bookclub.app.feature.library.models

import com.bookclub.app.feature.userbook.models.APIBook

/** Compact book identity used by Library-owned projections and selection flows. */
data class BookSummary(
    val id: String,
    val title: String,
    val author: String,
    /** Android image loading consumes the URL string directly; iOS exposes URL?. */
    val coverURL: String?,
    val pageCount: Int?,
) {
    constructor(book: APIBook) : this(
        id = book.id,
        title = book.title,
        author = book.authorLine,
        coverURL = book.coverURL,
        pageCount = book.pageCount.takeIf { it > 0 },
    )
}
