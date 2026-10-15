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
