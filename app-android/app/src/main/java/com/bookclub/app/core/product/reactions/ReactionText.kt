package com.bookclub.app.core.product.reactions

/**
 * API text limits are Unicode-scalar limits, rather than Kotlin UTF-16 code-unit limits. Keep
 * the UI and transport validation on the same boundary so an emoji cannot be split in half.
 */
internal fun String.takeCodePoints(max: Int): String {
    require(max >= 0) { "max must be non-negative" }
    val count = codePointCount(0, length)
    if (count <= max) return this
    return substring(0, offsetByCodePoints(0, max))
}

internal fun String.hasAtMostCodePoints(max: Int): Boolean {
    require(max >= 0) { "max must be non-negative" }
    return codePointCount(0, length) <= max
}

/** Grapheme-cluster boundaries of [value] (offsets after each cluster), as Swift `Character`s. */
private fun graphemeEnds(value: String): List<Int> {
    if (value.isEmpty()) return emptyList()
    val breaks = java.text.BreakIterator.getCharacterInstance()
    breaks.setText(value)
    val ends = ArrayList<Int>()
    var end = breaks.next()
    while (end != java.text.BreakIterator.DONE) {
        ends += end
        end = breaks.next()
    }
    return ends
}

/** Characters a draft occupies. Counted as grapheme clusters, as iOS `PageReactionLimit.count`. */
internal const val PAGE_REACTION_CHARACTER_LIMIT = 200

internal fun graphemeCount(value: String): Int = graphemeEnds(value).size

internal fun pageReactionCharacterCount(text: String, emoji: String?): Int =
    graphemeCount(text) + (emoji?.let(::graphemeCount) ?: 0)

/** Trims [value] so the draft, with its emoji, stays within the limit. */
internal fun limitedPageReactionText(value: String, emoji: String?): String {
    val allowed = (PAGE_REACTION_CHARACTER_LIMIT - (emoji?.let(::graphemeCount) ?: 0)).coerceAtLeast(0)
    val ends = graphemeEnds(value)
    if (ends.size <= allowed) return value
    return if (allowed == 0) "" else value.substring(0, ends[allowed - 1])
}

/** One grapheme cluster that contains an emoji scalar, as iOS `PageReactionLimit.isSingleEmoji`. */
internal fun isSingleEmoji(value: String): Boolean {
    if (value.isEmpty()) return false
    val breaks = android.icu.text.BreakIterator.getCharacterInstance()
    breaks.setText(value)
    if (breaks.next() != value.length) return false
    val points = value.codePoints().toArray()
    val hasEmoji = points.any {
        android.icu.lang.UCharacter.hasBinaryProperty(it, android.icu.lang.UProperty.EMOJI)
    }
    if (!hasEmoji) return false
    return points.size > 1 || android.icu.lang.UCharacter.hasBinaryProperty(
        points[0],
        android.icu.lang.UProperty.EMOJI_PRESENTATION,
    )
}
