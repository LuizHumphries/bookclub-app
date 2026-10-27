package com.bookclub.app.feature.userbook.models

import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.core.product.locale
import com.bookclub.app.feature.userbook.models.ReadingStatus
import com.bookclub.app.ui.components.BookclubCompletionStats
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt
internal fun statusLabel(entry: LibraryBook, copy: ProductCopy, language: ProductLanguage): String = copy.text(
    when (entry.status) {
        ReadingStatus.reading -> "bookStatusReading"
        ReadingStatus.paused -> "bookStatusPaused"
        ReadingStatus.completed -> "bookStatusFinished"
        ReadingStatus.abandoned -> "bookStatusAbandoned"
        null, ReadingStatus.unknown -> "bookStatusWantToRead"
    },
    language,
)

internal fun statusLabel(entry: LibraryBook, copy: BookclubCopy): String = copy.text(
    when (entry.status) {
        ReadingStatus.reading -> "bookStatusReading"
        ReadingStatus.paused -> "bookStatusPaused"
        ReadingStatus.completed -> "bookStatusFinished"
        ReadingStatus.abandoned -> "bookStatusAbandoned"
        null, ReadingStatus.unknown -> "bookStatusWantToRead"
    },
)

internal fun bookCategory(entry: LibraryBook, copy: ProductCopy, language: ProductLanguage): String? {
    val category = entry.book.mainCategory ?: entry.book.categories.firstOrNull() ?: return null
    val subject = category.substringAfterLast('/').trim().ifBlank { null } ?: return null
    return copy.libraryCategoryLabel(subject, language)
}

internal fun bookCategory(entry: LibraryBook, copy: BookclubCopy): String? {
    val category = entry.book.mainCategory ?: entry.book.categories.firstOrNull() ?: return null
    val subject = category.substringAfterLast('/').trim().ifBlank { null } ?: return null
    return copy.libraryCategoryLabel(subject)
}

internal fun readingPeriod(
    record: APIReadingRecord,
    fallbackIndex: Int,
    copy: ProductCopy,
    language: ProductLanguage,
): String = readingPeriod(record, fallbackIndex, language) { key, parameters ->
    copy.text(key, language, parameters = parameters)
}

internal fun readingPeriod(
    record: APIReadingRecord,
    fallbackIndex: Int,
    copy: BookclubCopy,
): String = readingPeriod(record, fallbackIndex, copy.language) { key, parameters ->
    copy.text(key, parameters = parameters)
}

private fun readingPeriod(
    record: APIReadingRecord,
    fallbackIndex: Int,
    language: ProductLanguage,
    text: (String, Map<String, String>) -> String,
): String {
    val instant = listOf(record.startedAt, record.completedAt, record.updatedAt)
        .firstNotNullOfOrNull { value -> value?.let { runCatching { Instant.parse(it) }.getOrNull() } }
    if (instant == null) {
        return text("bookPreviousReading", mapOf("number" to fallbackIndex.toString()))
    }
    val locale = if (language == ProductLanguage.PortugueseBR) Locale.forLanguageTag("pt-BR") else Locale.US
    return DateTimeFormatter.ofPattern("MMMM yyyy", locale)
        .format(instant.atZone(ZoneId.systemDefault()))
}

internal fun historyDetail(
    record: APIReadingRecord,
    fallbackTotal: Long,
    copy: ProductCopy,
    language: ProductLanguage,
): String {
    val status = copy.text(
        when (record.status) {
            ReadingStatus.reading -> "bookStatusReading"
            ReadingStatus.paused -> "bookStatusPaused"
            ReadingStatus.completed -> "bookStatusFinished"
            ReadingStatus.abandoned -> "bookStatusAbandoned"
            ReadingStatus.unknown -> "bookStatusNotStarted"
        },
        language,
    )
    val pages = copy.text(
        "bookReadingPages",
        language,
        parameters = mapOf(
            "page" to record.currentPage.toString(),
            "total" to (record.pageCount.takeIf { it > 0 } ?: fallbackTotal).toString(),
        ),
    )
    return buildList {
        add(status)
        readingDurationText(record, copy, language)?.let { duration ->
            add(
                copy.text(
                    "bookFinishedIn",
                    language,
                    parameters = mapOf("duration" to duration),
                )
            )
        }
        add(pages)
    }.joinToString(" · ")
}

internal fun readingDurationText(
    record: APIReadingRecord,
    copy: ProductCopy,
    language: ProductLanguage,
): String? {
    if (record.status != ReadingStatus.completed) return null
    val start = record.startedAt?.let { runCatching { Instant.parse(it) }.getOrNull() }
    val end = record.completedAt?.let { runCatching { Instant.parse(it) }.getOrNull() }
    if (start == null || end == null) return null
    val minutes = (Duration.between(start, end).seconds.coerceAtLeast(0) / 60.0)
        .roundToInt()
        .coerceAtLeast(1)
    return when {
        minutes < 60 -> copy.text("bookDurationMinutes", language, parameters = mapOf("count" to minutes.toString()))
        minutes < 1440 -> copy.text("bookDurationHours", language, parameters = mapOf("count" to (minutes / 60).coerceAtLeast(1).toString()))
        else -> copy.text("bookDurationDays", language, parameters = mapOf("count" to (minutes / 1440).coerceAtLeast(1).toString()))
    }
}

internal fun finishStatsFor(entry: LibraryBook): BookclubCompletionStats =
    BookclubCompletionStats(
        pagesRead = entry.currentPage.coerceAtLeast(0L),
        durationDays = entry.record?.let { record ->
            val start = record.startedAt?.let { runCatching { Instant.parse(it) }.getOrNull() }
            val end = record.completedAt?.let { runCatching { Instant.parse(it) }.getOrNull() }
            if (start == null || end == null) {
                null
            } else {
                Duration.between(start, end).toDays().toInt().coerceAtLeast(1)
            }
        },
    )

internal fun pageLineForBook(copy: ProductCopy, language: ProductLanguage, page: Long, total: Long): String = copy.text(
    "homePageOf",
    language,
    parameters = mapOf("page" to page.toString(), "total" to total.toString()),
)
