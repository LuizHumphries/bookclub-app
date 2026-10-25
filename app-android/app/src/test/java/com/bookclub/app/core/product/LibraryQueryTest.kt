package com.bookclub.app.core.product

import com.bookclub.app.feature.userbook.models.APIUserBook
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.library.models.LibraryQuery
import com.bookclub.app.core.product.catalog.CatalogBook
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.sharedreading.*
import com.bookclub.app.core.product.userbook.*
import java.time.*
import kotlinx.serialization.json.*
import mockwebserver3.*
import org.junit.Assert.*
import org.junit.Test

class LibraryQueryTest {
    @Test
    fun libraryQuerySortsAndFiltersAgainstTheSelectedRecordAndLocalDate() {
        fun entry(
            id: String,
            title: String,
            categories: List<String>,
            createdAt: String,
            updatedAt: String,
            record: ReadingRecord?,
            history: List<ReadingRecord> = emptyList(),
        ): LibraryBook {
            val book = record?.book ?: CatalogBook(
                id = id,
                title = title,
                pageCount = 336,
                categories = categories,
            )
            return LibraryBook(
                userBook = APIUserBook(id = id, createdAt = createdAt, updatedAt = updatedAt, book = book),
                record = record,
                history = history,
            )
        }

        fun record(id: String, userBookId: String, status: String, updatedAt: String, completedAt: String?, book: CatalogBook) =
            ReadingRecord(
                id = id, userBookId = userBookId, status = status, currentPage = if (status == "completed") 336 else 12,
                totalPagesSnapshot = 336, completedAt = completedAt, updatedAt = updatedAt, book = book,
            )

        val b1Book = CatalogBook(id = "b1", title = "Élan", pageCount = 336, categories = listOf(" Fantasy ", "fantasy"))
        val b2Book = CatalogBook(id = "b2", title = "A book", pageCount = 336, categories = listOf("Fantasy"))
        val b3Book = CatalogBook(id = "b3", title = "The book", pageCount = 336)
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
    fun libraryQueryEmptyResetClearsOnlyGenreAndDateFilters() {
        val query = LibraryQuery(
            sort = LibrarySortOption.TitleZa,
            genre = LibraryGenreFilter.Unknown,
            date = LibraryDateFilter.Year(2024),
        )

        assertTrue(query.hasContentFilters)
        val cleared = query.withoutContentFilters
        assertEquals(LibrarySortOption.TitleZa, cleared.sort)
        assertFalse(cleared.hasContentFilters)
    }
}
