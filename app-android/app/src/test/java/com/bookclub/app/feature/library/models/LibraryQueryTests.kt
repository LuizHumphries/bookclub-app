package com.bookclub.app.feature.library.models

import com.bookclub.app.feature.userbook.models.APIBook
import com.bookclub.app.feature.userbook.models.APIReadingRecord
import com.bookclub.app.feature.userbook.models.ReadingStatus
import com.bookclub.app.feature.userbook.models.APIUserBook
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryQueryTests {
    private fun entry(
        id: String,
        title: String,
        categories: List<String>,
        createdAt: String,
        updatedAt: String,
        record: APIReadingRecord?,
        history: List<APIReadingRecord> = emptyList(),
        plannedYear: Int? = null,
    ): LibraryBook {
        val book = record?.book ?: APIBook(
            id = id,
            title = title,
            pageCount = 336,
            categories = categories,
        )
        return LibraryBook(
            userBook = APIUserBook(id = id, createdAt = createdAt, updatedAt = updatedAt, plannedYear = plannedYear, book = book),
            record = record,
            history = history,
        )
    }

    @Test
    fun libraryQuerySortsAndFiltersAgainstTheSelectedRecordAndLocalDate() {
        fun record(id: String, userBookId: String, status: String, updatedAt: String, completedAt: String?, book: APIBook) =
            APIReadingRecord(
                id = id, userBookId = userBookId, status = ReadingStatus.fromWire(status), currentPage = if (status == "completed") 336 else 12,
                totalPagesSnapshot = 336, completedAt = completedAt, updatedAt = updatedAt, book = book,
            )

        val b1Book = APIBook(id = "b1", title = "Élan", pageCount = 336, categories = listOf(" Fantasy ", "fantasy"))
        val b2Book = APIBook(id = "b2", title = "A book", pageCount = 336, categories = listOf("Fantasy"))
        val b3Book = APIBook(id = "b3", title = "The book", pageCount = 336)
        val b1Record = record("r1", "b1", "completed", "2026-09-03T00:00:00Z", "2024-02-29T12:00:00Z", b1Book)
        val b2Old = record("r2-old", "b2", "completed", "2026-01-01T00:00:00Z", "2020-01-01T00:00:00Z", b2Book)
        val b2Current = record("r2", "b2", "paused", "2026-09-02T00:00:00Z", null, b2Book)
        val b3Record = record("r3", "b3", "completed", "2026-09-04T00:00:00Z", null, b3Book)
        val entries = listOf(
            entry("b1", "Élan", b1Book.categories, "2026-01-01T00:00:00Z", "2026-09-01T00:00:00Z", b1Record, listOf(b1Record)),
            entry("b2", "A book", b2Book.categories, "2024-03-01T01:00:00Z", "2026-09-05T00:00:00Z", b2Current, listOf(b2Old, b2Current)),
            entry("b3", "The book", b3Book.categories, "2026-03-01T00:00:00Z", "2026-08-01T00:00:00Z", b3Record, listOf(b3Record)),
        )
        val zone = ZoneId.of("America/Sao_Paulo")

        assertEquals(listOf("b2", "b3", "b1"), LibraryQuery().applyTo(entries, LibraryFilter.All, zone).map(LibraryBook::id))
        assertEquals(listOf("b3", "b1", "b2"), LibraryQuery(sort = LibrarySortOption.DateAdded).applyTo(entries, LibraryFilter.All, zone).map(LibraryBook::id))
        assertEquals(listOf("b2", "b1", "b3"), LibraryQuery(sort = LibrarySortOption.TitleAz).applyTo(entries, LibraryFilter.All, zone).map(LibraryBook::id))
        assertEquals(listOf("b3", "b1", "b2"), LibraryQuery(sort = LibrarySortOption.TitleZa).applyTo(entries, LibraryFilter.All, zone).map(LibraryBook::id))
        assertEquals(listOf("b2", "b1"), LibraryQuery(date = LibraryDateFilter.Year(2024)).applyTo(entries, LibraryFilter.All, zone).map(LibraryBook::id))
        assertEquals(
            listOf("b2", "b1"),
            LibraryQuery(date = LibraryDateFilter.Custom(LocalDate.of(2024, 2, 29), LocalDate.of(2024, 2, 29)))
                .applyTo(entries, LibraryFilter.All, zone).map(LibraryBook::id),
        )
        assertEquals(listOf("b3"), LibraryQuery(genre = LibraryGenreFilter.Unknown).applyTo(entries, LibraryFilter.All, zone).map(LibraryBook::id))
        assertEquals(
            listOf("b1"),
            LibraryQuery(genre = LibraryGenreFilter.Category("fantasy"), date = LibraryDateFilter.Year(2024))
                .applyTo(entries, LibraryFilter.Finished, zone).map(LibraryBook::id),
        )
        val specialCaseEntry = entry(
            id = "b4",
            title = "Straße",
            categories = listOf("  FANTASY\u00A0  "),
            createdAt = "2026-01-01T00:00:00Z",
            updatedAt = "2026-01-01T00:00:00Z",
            record = null,
        )
        assertEquals(
            listOf("b4"),
            LibraryQuery(genre = LibraryGenreFilter.Category("fantasy"))
                .applyTo(listOf(specialCaseEntry), LibraryFilter.All, zone).map(LibraryBook::id),
        )
        assertEquals("2024-03-01T01:00:00Z", entries[1].selectedLibraryDate?.toString())
        assertEquals(null, entries[2].selectedLibraryDate)
    }

    @Test
    fun libraryQueryEmptyResetClearsContentFiltersButKeepsSort() {
        val query = LibraryQuery(
            sort = LibrarySortOption.TitleZa,
            genre = LibraryGenreFilter.Unknown,
            date = LibraryDateFilter.Year(2024),
            plannedYear = LibraryPlannedYearFilter.Year(2026),
        )

        assertTrue(query.hasContentFilters)
        val cleared = query.withoutContentFilters
        assertEquals(LibrarySortOption.TitleZa, cleared.sort)
        assertEquals(LibraryPlannedYearFilter.Any, cleared.plannedYear)
        assertFalse(cleared.hasContentFilters)
    }

    @Test
    fun plannedYearFiltersKeepBooksWithNoPlannedYearSeparate() {
        val rows = listOf(
            entry("p2025", "Planned 2025", emptyList(), "", "", null, plannedYear = 2025),
            entry("p2026", "Planned 2026", emptyList(), "", "", null, plannedYear = 2026),
            entry("none", "No planned year", emptyList(), "", "", null),
        )

        assertEquals(
            listOf("p2025"),
            LibraryQuery(plannedYear = LibraryPlannedYearFilter.Year(2025))
                .applyTo(rows, LibraryFilter.All, ZoneId.of("UTC")).map(LibraryBook::id),
        )
        assertEquals(
            listOf("none"),
            LibraryQuery(plannedYear = LibraryPlannedYearFilter.None)
                .applyTo(rows, LibraryFilter.All, ZoneId.of("UTC")).map(LibraryBook::id),
        )
    }
}
