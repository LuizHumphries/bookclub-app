package com.bookclub.app.core.copy

/** Localized copy adapter passed through new feature component boundaries. */
internal data class BookclubCopy(
    private val catalog: ProductCopy,
    val language: ProductLanguage,
) {
    fun text(member: String, variant: Int = 1, parameters: Map<String, String> = emptyMap()): String =
        catalog.text(member, language, variant, parameters)

    fun readingGoalNumber(value: Double): String = catalog.readingGoalNumber(value, language)
    fun readingGoalBooksCount(finished: Int, target: Int): String =
        catalog.readingGoalBooksCount(finished, target, language)
    val readingGoalReached: String get() = catalog.readingGoalReached(language)
    val cancelAction: String get() = catalog.text("cancelAction", language)
    val retryAction: String get() = catalog.text("retryAction", language)
}

internal fun ProductCopy.bookclubCopy(language: ProductLanguage): BookclubCopy = BookclubCopy(this, language)
