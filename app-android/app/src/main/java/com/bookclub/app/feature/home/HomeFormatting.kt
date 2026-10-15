package com.bookclub.app.feature.home

import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage

internal fun pageLine(copy: ProductCopy, language: ProductLanguage, page: Int, total: Int): String = copy.text(
    "homePageOf",
    language,
    parameters = mapOf("page" to page.toString(), "total" to total.toString()),
)

internal fun clubSummary(
    copy: ProductCopy,
    language: ProductLanguage,
    members: Int,
    books: Int,
): String {
    val memberText = copy.text(
        "clubMemberCount",
        language,
        variant = if (members == 1) 1 else 2,
        parameters = mapOf("count" to members.toString()),
    )
    val bookText = copy.text(
        "clubBookCount",
        language,
        variant = if (books == 1) 1 else 2,
        parameters = mapOf("count" to books.toString()),
    )
    return "$memberText · $bookText"
}
