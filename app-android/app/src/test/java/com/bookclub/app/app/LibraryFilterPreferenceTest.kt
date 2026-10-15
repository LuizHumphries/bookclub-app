package com.bookclub.app.app

import com.bookclub.app.core.product.catalog.CatalogBook
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.core.product.library.LibraryFilter
import com.bookclub.app.core.product.userbook.ReadingRecord
import com.bookclub.app.core.product.userbook.UserBook
import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryFilterPreferenceTest {
    @Test
    fun initialLibraryFilterUsesTheRequestedPriority() {
        assertEquals(
            LibraryFilter.Reading,
            preferredLibraryFilter(listOf(entry("reading"), entry("want"), entry("paused"), entry("finished"))),
        )
        assertEquals(
            LibraryFilter.WantToRead,
            preferredLibraryFilter(listOf(entry("want"), entry("paused"), entry("finished"))),
        )
        assertEquals(
            LibraryFilter.Paused,
            preferredLibraryFilter(listOf(entry("paused"), entry("finished"))),
        )
        assertEquals(
            LibraryFilter.Finished,
            preferredLibraryFilter(listOf(entry("finished"))),
        )
        assertEquals(LibraryFilter.All, preferredLibraryFilter(emptyList()))
        assertEquals(
            LibraryFilter.Finished,
            resolveInitialLibraryFilter(LibraryFilter.Finished, listOf(entry("finished"), entry("want"))),
        )
        assertEquals(
            LibraryFilter.WantToRead,
            resolveInitialLibraryFilter(LibraryFilter.Finished, listOf(entry("want"))),
        )
    }

    private fun entry(status: String): LibraryEntry {
        val book = CatalogBook(id = "catalog-$status", title = status, pageCount = 100)
        val wireStatus = when (status) {
            "want" -> null
            "finished" -> "completed"
            else -> status
        }
        val record = if (wireStatus == null) {
            null
        } else {
            ReadingRecord(
                id = "record-$status",
                userBookId = status,
                status = wireStatus,
                totalPagesSnapshot = 100,
                book = book,
            )
        }
        return LibraryEntry(
            userBook = UserBook(id = status, book = book),
            currentRecord = record,
            history = emptyList(),
        )
    }
}
