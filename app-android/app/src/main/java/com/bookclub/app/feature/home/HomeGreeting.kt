package com.bookclub.app.feature.home

import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.core.product.userbook.ReadingStatus

internal fun homeGreetingVariant(hour: Int): Int = when (hour) {
    in 5..11 -> 1
    in 12..17 -> 2
    else -> 3
}

internal fun homeGreetingText(
    copy: ProductCopy,
    language: ProductLanguage,
    readings: List<LibraryBook>,
    hour: Int,
): String {
    val activeReading = readings.firstOrNull {
        it.status == ReadingStatus.Reading || it.status == ReadingStatus.Paused
    }
    return activeReading?.let {
        copy.text(
            "homeGreetingResume",
            language,
            parameters = mapOf("title" to it.book.title),
        )
    } ?: copy.text(
        "homeGreeting",
        language,
        variant = homeGreetingVariant(hour),
    )
}
