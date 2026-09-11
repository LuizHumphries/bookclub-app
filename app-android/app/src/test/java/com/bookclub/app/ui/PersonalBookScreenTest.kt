package com.bookclub.app.ui

import com.bookclub.app.core.product.CatalogBook
import com.bookclub.app.core.product.LibraryEntry
import com.bookclub.app.core.product.UserBook
import com.bookclub.app.core.product.UserBookAnnotationVisibility
import com.bookclub.app.core.product.UserBookAnnotationAudience
import com.bookclub.app.core.product.UserBookNotePrivacyMode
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

    @Test
    fun perClubSelectionKeepsOnlyExplicitClubAudienceIds() {
        val perClub = UserBookAnnotationAudience.selectedClubs(listOf("club-b", "club-a"))
        val allClubs = UserBookAnnotationAudience.AllClubs

        assertEquals(setOf("club-a", "club-b"), perClubSelection(perClub))
        assertTrue(perClubSelection(allClubs).isEmpty())
    }

    @Test
    fun notePrivacyModeUsesSafeNewNoteAudienceUntilPerNoteSelection() {
        assertEquals(
            UserBookAnnotationAudience.AllClubs,
            UserBookNotePrivacyMode.AllClubs.defaultNewNoteAudience(),
        )
        assertEquals(
            UserBookAnnotationAudience.Private,
            UserBookNotePrivacyMode.AllPrivate.defaultNewNoteAudience(),
        )
        assertEquals(
            UserBookAnnotationAudience.Private,
            UserBookNotePrivacyMode.PerClub.defaultNewNoteAudience(),
        )
    }
}
