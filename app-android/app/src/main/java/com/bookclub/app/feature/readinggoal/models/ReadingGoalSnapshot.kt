package com.bookclub.app.feature.readinggoal.models

import kotlinx.serialization.Serializable
import java.net.URI
import kotlin.math.floor

internal object ReadingGoalSelection {
    const val limit = 500
    fun adding(bookID: String, selected: Set<String>): List<String>? =
        (selected + bookID).takeIf { it.size <= limit }?.sorted()
}

/** One calendar year's server-owned reading goal and its independently paged book lists. */
@Serializable
data class ReadingGoalSnapshot(
    val year: Int,
    val targetBooks: Int? = null,
    val finishedCount: Int = 0,
    val pace: ReadingGoalPace? = null,
    val reachedAt: String? = null,
    val plannedAndFinished: Int = 0,
    val goalBooks: List<ReadingGoalBook>? = null,
    var finishedBooks: ReadingGoalBookPage<ReadingGoalFinishedBook> = ReadingGoalBookPage(),
    var plannedBooks: ReadingGoalBookPage<ReadingGoalPlannedBook> = ReadingGoalBookPage(),
) {
    val hasGoal: Boolean get() = targetBooks != null
    val isReached: Boolean get() = targetBooks?.let { it > 0 && finishedCount >= it } ?: false
}

/** Pace is displayed as a neutral sentence; negative values never affect color or status. */
@Serializable
data class ReadingGoalPace(
    val expectedBooks: Double,
    val actualBooks: Int,
    val asOf: String,
) {
    val difference: Int get() = floor(actualBooks - expectedBooks).toInt()
}

@Serializable
data class ReadingGoalBookPage<T>(
    val items: List<T> = emptyList(),
    val page: Int = 1,
    val limit: Int = 20,
    val hasNextPage: Boolean = false,
)

@Serializable
data class ReadingGoalFinishedBook(
    val readingRecordId: String,
    val userBookId: String,
    val bookId: String,
    val title: String,
    val coverImageUrl: String? = null,
) {
    val id: String get() = readingRecordId
    val coverUrl: String? get() = coverImageUrl?.takeIf { runCatching { URI(it).isAbsolute }.getOrDefault(false) }
}

@Serializable
data class ReadingGoalPlannedBook(
    val userBookId: String,
    val bookId: String,
    val title: String,
    val coverImageUrl: String? = null,
) {
    val id: String get() = userBookId
    val coverUrl: String? get() = coverImageUrl?.takeIf { runCatching { URI(it).isAbsolute }.getOrDefault(false) }
}

/** One selected book and whether it was finished during this goal's year. */
@Serializable
data class ReadingGoalBook(
    val userBookId: String,
    val bookId: String,
    val title: String,
    val coverImageUrl: String? = null,
    val finishedInGoalYear: Boolean,
) {
    val id: String get() = userBookId
    val coverUrl: String? get() = coverImageUrl?.takeIf { runCatching { URI(it).isAbsolute }.getOrDefault(false) }
}

@Serializable
data class PutReadingGoalRequest(val targetBooks: Int? = null, val selectedBookIds: List<String>? = null)
