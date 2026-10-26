package com.bookclub.app.feature.home

import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.userbook.models.ReadingStatus

internal fun homeGreetingVariant(hour: Int): Int = when (hour) {
    in 5..11 -> 1
    in 12..17 -> 2
    else -> 3
}

internal fun homeGreetingText(
    copy: BookclubCopy,
    readings: List<LibraryBook>,
    hour: Int,
): String {
    val activeReading = readings.firstOrNull {
        it.status == ReadingStatus.reading || it.status == ReadingStatus.paused
    }
    return activeReading?.let {
        copy.text(
            "homeGreetingResume",
            parameters = mapOf("title" to it.book.title),
        )
    } ?: copy.text(
        "homeGreeting",
        variant = homeGreetingVariant(hour),
    )
}
