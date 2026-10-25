package com.bookclub.app.feature.library.models

import com.bookclub.app.core.product.library.LibraryCategoryOption
import com.bookclub.app.core.product.library.LibraryDateFilter
import com.bookclub.app.core.product.library.LibraryFilter
import com.bookclub.app.core.product.library.LibraryGenreFilter
import com.bookclub.app.core.product.library.LibrarySortOption
import android.icu.lang.UCharacter
import java.text.Normalizer
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

data class LibraryQuery(
    val sort: LibrarySortOption = LibrarySortOption.LatestActivity,
    val genre: LibraryGenreFilter = LibraryGenreFilter.All,
    val date: LibraryDateFilter = LibraryDateFilter.All,
    val plannedYear: LibraryPlannedYearFilter = LibraryPlannedYearFilter.Any,
) {
    /** Sorting changes order only; genre and date determine whether results exist. */
    val hasContentFilters: Boolean
        get() = genre != LibraryGenreFilter.All || date != LibraryDateFilter.All || plannedYear != LibraryPlannedYearFilter.Any

    val withoutContentFilters: LibraryQuery
        get() = copy(genre = LibraryGenreFilter.All, date = LibraryDateFilter.All, plannedYear = LibraryPlannedYearFilter.Any)

    fun applyTo(
        entries: List<LibraryBook>,
        filter: LibraryFilter,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): List<LibraryBook> = entries
        .asSequence()
        .filter(filter::matches)
        .filter { entry ->
            when (val selected = genre) {
                LibraryGenreFilter.All -> true
                LibraryGenreFilter.Unknown -> entry.categoryKeys.isEmpty()
                is LibraryGenreFilter.Category -> selected.key in entry.categoryKeys
            }
        }
        .filter { date.matches(it.selectedLibraryDate, zoneId) }
        .filter { plannedYear.matches(it.userBook.plannedYear) }
        .sortedWith(Comparator { left, right -> compareEntries(left, right) })
        .toList()

    private fun compareEntries(left: LibraryBook, right: LibraryBook): Int {
        val result = when (sort) {
            LibrarySortOption.LatestActivity -> compareInstants(left.lastActivity, right.lastActivity, descending = true)
            LibrarySortOption.DateAdded -> compareInstants(
                parseLibraryInstant(left.userBook.createdAt),
                parseLibraryInstant(right.userBook.createdAt),
                descending = true,
            )
            LibrarySortOption.TitleAz -> compareValues(normalizeLibraryKey(left.book.title), normalizeLibraryKey(right.book.title))
            LibrarySortOption.TitleZa -> compareValues(normalizeLibraryKey(right.book.title), normalizeLibraryKey(left.book.title))
        }
        return if (result != 0) result else left.id.compareTo(right.id)
    }

    private fun compareInstants(left: Instant?, right: Instant?, descending: Boolean): Int {
        if (left == null && right == null) return 0
        if (left == null) return 1
        if (right == null) return -1
        return if (descending) right.compareTo(left) else left.compareTo(right)
    }
}

/** Filters the shelf by the year a Want-to-read book is planned for. */
sealed interface LibraryPlannedYearFilter {
    data object Any : LibraryPlannedYearFilter
    data object None : LibraryPlannedYearFilter
    data class Year(val year: Int) : LibraryPlannedYearFilter

    fun matches(plannedYear: Int?): Boolean = when (this) {
        Any -> true
        None -> plannedYear == null
        is Year -> plannedYear == year
    }
}

internal fun LibraryDateFilter.matches(instant: Instant?, zoneId: ZoneId): Boolean {
    if (this is LibraryDateFilter.All) return true
    val localDate = instant?.atZone(zoneId)?.toLocalDate() ?: return false
    return when (this) {
        LibraryDateFilter.All -> true
        is LibraryDateFilter.Year -> localDate.year == year
        is LibraryDateFilter.Custom -> !localDate.isBefore(start) && !localDate.isAfter(end)
    }
}

internal fun parseLibraryInstant(value: String?): Instant? = value?.let { runCatching { Instant.parse(it) }.getOrNull() }

internal fun normalizeLibraryKey(value: String): String {
    val decomposed = Normalizer
        .normalize(value.trim(), Normalizer.Form.NFKD)
        .replace(Regex("\\p{M}+"), "")
    val folded = runCatching { UCharacter.foldCase(decomposed, true) }
        .getOrNull()
        // Android unit tests run against framework stubs. Keep their fallback
        // deterministic while real devices use ICU's full Unicode mapping.
        ?: decomposed.uppercase(Locale.ROOT).lowercase(Locale.ROOT)
    val result = StringBuilder()
    var pendingWhitespace = false
    for (character in folded) {
        if (character.isWhitespace()) {
            pendingWhitespace = result.isNotEmpty()
        } else {
            if (pendingWhitespace) result.append(' ')
            result.append(character)
            pendingWhitespace = false
        }
    }
    return result.toString()
}
