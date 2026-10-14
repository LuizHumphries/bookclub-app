package com.bookclub.app.core.product.reactions

import java.security.MessageDigest
import java.time.Instant

data class MergedReactionsSection(
    val page: Int?,
    val pageEnd: Int?,
    val legacyRows: List<ReactionProjection>,
    val pageRows: List<PageReactionRow>,
) {
    val id: String get() = "${page ?: "whole"}-${pageEnd ?: "single"}"
    val count: Int get() = legacyRows.size + pageRows.size
    val startPage: Int get() = page ?: 0
    val newestDate: Instant
        get() = (legacyRows.mapNotNull { it.createdAt.toInstantOrNull() } +
            pageRows.mapNotNull { it.createdAt.toInstantOrNull() }).maxOrNull() ?: Instant.MIN
    fun containsPage(requestedPage: Int): Boolean =
        page != null && requestedPage >= page && requestedPage <= (pageEnd ?: page)
}

data class MergedReactionSectionRows(
    val legacyRows: List<ReactionProjection>,
    val pageRows: List<PageReactionRow>,
)

fun mergedReactionSectionRows(
    section: MergedReactionsSection,
    expanded: Boolean,
): MergedReactionSectionRows = if (expanded) {
    MergedReactionSectionRows(section.legacyRows, section.pageRows)
} else {
    MergedReactionSectionRows(emptyList(), emptyList())
}

/** Merges equal exact-page rows and keeps ranges as their own immutable section. */
fun mergedReactionSections(
    legacyGroups: List<ReactionGroup>,
    pageRows: List<PageReactionRow>,
    sort: ReactionsSort,
): List<MergedReactionsSection> {
    val legacyByKey = legacyGroups.associateBy { it.page to null }
    val pageByKey = pageRows.groupBy { row ->
        row.bookPage to row.bookPageEnd?.takeUnless { end -> end == row.bookPage }
    }
    val keys = (legacyByKey.keys + pageByKey.keys).distinct()
    val sections = keys.map { (page, end) ->
        val legacy = legacyByKey[page to end]?.rows.orEmpty()
        val pageRowsForSection = pageByKey[page to end].orEmpty()
        MergedReactionsSection(
            page = page,
            pageEnd = end,
            legacyRows = legacy,
            pageRows = pageReactionRowsSorted(pageRowsForSection, sort),
        )
    }
    return if (sort == ReactionsSort.BookOrder) {
        sections.sortedWith(compareBy<MergedReactionsSection>({ it.page == null }, { it.startPage }, { it.pageEnd ?: it.startPage }, { it.id }))
    } else {
        sections.sortedWith(compareByDescending<MergedReactionsSection> { it.newestDate }
            .thenBy { it.page == null }
            .thenBy { it.startPage }
            .thenBy { it.pageEnd ?: it.startPage }
            .thenBy { it.id })
    }
}

/** Returns owner/Club feed rows that cover a page without duplicating range rows. */
fun mergedReactionSectionsOnPage(
    page: Int,
    sections: List<MergedReactionsSection>,
): List<MergedReactionsSection> = sections.filter { it.containsPage(page) }

/** A semantic idempotency fingerprint; media bytes never enter the durable mutation journal. */
internal fun PageReactionContentInput.semanticFingerprint(): String {
    // Length-prefix every field so user-provided separators cannot make two payloads share a
    // mutation identity. Empty and omitted captions intentionally normalize to the same field.
    fun field(value: String): String = "${value.length}:$value"
    val fields = when (this) {
        is PageReactionContentInput.Text -> listOf("text", value)
        is PageReactionContentInput.Emoji -> listOf("emoji", value)
        is PageReactionContentInput.Image -> listOf("image", dataUrl, altText, caption.orEmpty())
        is PageReactionContentInput.Gif -> listOf("gif", dataUrl, altText, caption.orEmpty())
    }
    val canonical = fields.joinToString(separator = "", transform = ::field)
    return MessageDigest.getInstance("SHA-256")
        .digest(canonical.toByteArray(Charsets.UTF_8))
        .joinToString("") { byte -> "%02x".format(byte) }
}
