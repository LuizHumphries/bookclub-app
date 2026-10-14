package com.bookclub.app.core.product

import com.bookclub.app.core.product.userbook.BookNoteDeletion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BookNoteDeletionTest {
    @Test
    fun deletesOnlyTheConfirmedOccurrenceOfDuplicateText() {
        val notes = listOf("First note", "Repeated note", "Middle note", "Repeated note", "Last note")

        assertEquals(
            listOf("First note", "Repeated note", "Middle note", "Last note"),
            BookNoteDeletion(3, notes).remainingNotes(notes),
        )
    }

    @Test
    fun staleOrOutOfRangeConfirmationCannotDeleteAnotherNote() {
        val notes = listOf("Old note", "Kept note")

        assertNull(BookNoteDeletion(0, notes).remainingNotes(listOf("New note", "Kept note")))
        assertNull(BookNoteDeletion(-1, notes).remainingNotes(notes))
        assertNull(BookNoteDeletion(notes.size, notes).remainingNotes(notes))
    }

    @Test
    fun deletingTheLastNoteProducesAnEmptyArray() {
        assertEquals(emptyList<String>(), BookNoteDeletion(0, listOf("Only note")).remainingNotes(listOf("Only note")))
    }
}
