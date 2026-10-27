package com.bookclub.app.feature.home

import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.ProductLanguage

internal fun pageLine(copy: BookclubCopy, language: ProductLanguage, page: Long, total: Long): String = copy.text(
    "homePageOf",
    parameters = mapOf("page" to page.toString(), "total" to total.toString()),
)

internal fun clubSummary(
    copy: BookclubCopy,
    language: ProductLanguage,
    members: Int,
    books: Int,
): String {
    val memberText = copy.text(
        "clubMemberCount",
        variant = if (members == 1) 1 else 2,
        parameters = mapOf("count" to members.toString()),
    )
    val bookText = copy.text(
        "clubBookCount",
        variant = if (books == 1) 1 else 2,
        parameters = mapOf("count" to books.toString()),
    )
    return "$memberText · $bookText"
}
