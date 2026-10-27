package com.bookclub.app.feature.reactions.models

import com.bookclub.app.core.product.reactions.PageReactionRow
import com.bookclub.app.feature.library.models.parseLibraryInstant
import java.time.Instant

/** One collapsible range of PageReactions, matching the iOS feed section. */
data class ReactionsFeedSection(
    val page: Long?,
    val pageEnd: Long?,
    val pageRows: List<PageReactionRow>,
) {
    val id: String get() = "${page ?: "whole"}-${pageEnd ?: "single"}"
    val count: Int get() = pageRows.size
    val startPage: Long get() = page ?: Long.MAX_VALUE
    val endPage: Long get() = pageEnd ?: page ?: Long.MAX_VALUE
    val newestDate: Instant
        get() = pageRows.mapNotNull { parseLibraryInstant(it.createdAt) }.maxOrNull() ?: Instant.MIN

    fun contains(page: Long): Boolean = this.page != null && page in this.page..(pageEnd ?: this.page)
}
