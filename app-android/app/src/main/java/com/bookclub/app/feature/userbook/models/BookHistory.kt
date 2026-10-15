package com.bookclub.app.feature.userbook.models

import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.core.product.locale
import com.bookclub.app.core.product.userbook.ReadingRecord
import com.bookclub.app.core.product.userbook.ReadingStatus
import com.bookclub.app.ui.components.BookclubCompletionStats
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt
internal fun statusLabel(entry: LibraryEntry, copy: ProductCopy, language: ProductLanguage): String = copy.text(
    when (entry.status) {
        ReadingStatus.Reading -> "bookStatusReading"
        ReadingStatus.Paused -> "bookStatusPaused"
        ReadingStatus.Completed -> "bookStatusFinished"
        ReadingStatus.Abandoned -> "bookStatusAbandoned"
        null, ReadingStatus.Unknown -> "bookStatusWantToRead"
    },
    language,
)

internal fun bookCategory(entry: LibraryEntry, copy: ProductCopy, language: ProductLanguage): String? {
    val category = entry.book.mainCategory ?: entry.book.categories.firstOrNull() ?: return null
    val subject = category.substringAfterLast('/').trim().ifBlank { null } ?: return null
    return copy.libraryCategoryLabel(subject, language)
}

internal fun connectedClub(entry: LibraryEntry, state: BookclubUiState): Club? {
    for (club in state.product.library.clubs) {
        val snapshot = state.product.clubs.snapshots[club.id] ?: continue
        val clubBook = snapshot.books.firstOrNull {
            it.book.source == entry.book.source &&
                (it.book.id == entry.book.id ||
                    (!it.book.externalId.isNullOrBlank() && it.book.externalId == entry.book.externalId))
        } ?: continue
        val viewerId = club.viewerMembership?.id
        if (viewerId != null && snapshot.readings.any {
                it.clubMembershipId == viewerId &&
                    it.clubBookId == clubBook.id &&
                    !it.isPending &&
                    it.outcome != "withdrawn"
            }
        ) return club
    }
    return null
}

internal fun readingPeriod(
    record: ReadingRecord,
    fallbackIndex: Int,
    copy: ProductCopy,
    language: ProductLanguage,
): String {
    val instant = listOf(record.startedAt, record.completedAt, record.updatedAt)
        .firstNotNullOfOrNull { value -> value?.let { runCatching { Instant.parse(it) }.getOrNull() } }
    if (instant == null) {
        return copy.text("bookPreviousReading", language, parameters = mapOf("number" to fallbackIndex.toString()))
    }
    val locale = if (language == ProductLanguage.PortugueseBR) Locale.forLanguageTag("pt-BR") else Locale.US
    return DateTimeFormatter.ofPattern("MMMM yyyy", locale)
        .format(instant.atZone(ZoneId.systemDefault()))
}

internal fun historyDetail(
    record: ReadingRecord,
    fallbackTotal: Int,
    copy: ProductCopy,
    language: ProductLanguage,
): String {
    val status = copy.text(
        when (record.readingStatus) {
            ReadingStatus.Reading -> "bookStatusReading"
            ReadingStatus.Paused -> "bookStatusPaused"
            ReadingStatus.Completed -> "bookStatusFinished"
            ReadingStatus.Abandoned -> "bookStatusAbandoned"
            ReadingStatus.Unknown -> "bookStatusNotStarted"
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
    record: ReadingRecord,
    copy: ProductCopy,
    language: ProductLanguage,
): String? {
    if (record.readingStatus != ReadingStatus.Completed) return null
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

internal fun finishStatsFor(entry: LibraryEntry): BookclubCompletionStats =
    BookclubCompletionStats(
        pagesRead = entry.currentPage.coerceAtLeast(0),
        durationDays = entry.currentRecord?.let { record ->
            val start = record.startedAt?.let { runCatching { Instant.parse(it) }.getOrNull() }
            val end = record.completedAt?.let { runCatching { Instant.parse(it) }.getOrNull() }
            if (start == null || end == null) {
                null
            } else {
                Duration.between(start, end).toDays().toInt().coerceAtLeast(1)
            }
        },
    )

internal fun pageLineForBook(copy: ProductCopy, language: ProductLanguage, page: Int, total: Int): String = copy.text(
    "homePageOf",
    language,
    parameters = mapOf("page" to page.toString(), "total" to total.toString()),
)
