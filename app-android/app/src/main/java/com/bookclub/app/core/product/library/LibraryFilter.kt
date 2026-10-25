package com.bookclub.app.core.product.library

import com.bookclub.app.core.product.userbook.ReadingStatus
import com.bookclub.app.feature.library.models.LibraryBook
import java.time.LocalDate

/** Declaration order is the chip order. [matches] is the one status predicate: the Library list,
 * the Home stat counts and the initial-filter choice all read it, so a tile can never promise a
 * different number of books than the filter it opens shows. */
enum class LibraryFilter {
    Reading,
    Paused,
    OnTheGo,
    WantToRead,
    Finished,
    All;

    fun matches(entry: LibraryBook): Boolean = when (this) {
        All -> true
        Reading -> entry.status == ReadingStatus.Reading || entry.status == ReadingStatus.Unknown
        Paused -> entry.status == ReadingStatus.Paused
        OnTheGo -> Reading.matches(entry) || Paused.matches(entry)
        WantToRead -> entry.isWantToRead
        Finished -> entry.isFinished
    }
}

enum class LibrarySortOption {
    LatestActivity,
    DateAdded,
    TitleAz,
    TitleZa,
}

data class LibraryCategoryOption(val key: String, val label: String)

sealed interface LibraryGenreFilter {
    data object All : LibraryGenreFilter
    data object Unknown : LibraryGenreFilter
    data class Category(val key: String) : LibraryGenreFilter
}

sealed interface LibraryDateFilter {
    data object All : LibraryDateFilter
    data class Year(val year: Int) : LibraryDateFilter
    data class Custom(val start: LocalDate, val end: LocalDate) : LibraryDateFilter
}
