package com.bookclub.app.ui

import com.bookclub.app.core.product.CatalogBook
import com.bookclub.app.core.product.LibraryEntry
import com.bookclub.app.core.product.UserBook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonalBookScreenTest {
    @Test
    fun pendingCorrectionKeepsUndoReachableWhenCurrentRecordIsMissing() {
        val entry = LibraryEntry(
            userBook = UserBook(
                id = "book-1",
                book = CatalogBook(id = "catalog-1", title = "The Book"),
            ),
            currentRecord = null,
            history = emptyList(),
        )

        val actions = bookMenuActions(entry, hasPendingCompletionCorrection = true)

        assertEquals(listOf(BookMenuAction.DidNotFinish), actions)
    }

    @Test
    fun wantToReadBookWithoutCorrectionDoesNotExposeUndo() {
        val entry = LibraryEntry(
            userBook = UserBook(
                id = "book-1",
                book = CatalogBook(id = "catalog-1", title = "The Book"),
            ),
            currentRecord = null,
            history = emptyList(),
        )

        assertTrue(bookMenuActions(entry).isEmpty())
    }
}
