package com.bookclub.app.ui

import com.bookclub.app.core.product.catalog.CatalogBook
import com.bookclub.app.core.product.clubs.ClubBookAudienceOption
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.core.product.userbook.AnnotationKind
import com.bookclub.app.core.product.userbook.ReadingRecord
import com.bookclub.app.core.product.userbook.UserBook
import com.bookclub.app.core.product.userbook.UserBookAnnotation
import com.bookclub.app.core.product.userbook.UserBookAnnotationAudience
import com.bookclub.app.core.product.userbook.UserBookNotePrivacyMode
import com.bookclub.app.feature.clubs.detail.models.defaultClubVaultNoteAudience
import com.bookclub.app.feature.userbook.models.BookMenuAction
import com.bookclub.app.feature.userbook.models.bookMenuActions
import com.bookclub.app.feature.userbook.models.bookMenuShowsRemoveSeparator
import com.bookclub.app.feature.userbook.models.bookPageJumpOffsets
import com.bookclub.app.feature.userbook.models.pageAfterJump
import com.bookclub.app.feature.userbook.models.perClubSelection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UserBookScreenTest {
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
        assertFalse(bookMenuShowsRemoveSeparator(bookMenuActions(entry)))
    }

    @Test
    fun lifecycleActionsKeepTheSeparatorBeforeRemove() {
        val entry = LibraryEntry(
            userBook = UserBook(
                id = "book-1",
                book = CatalogBook(id = "catalog-1", title = "The Book"),
            ),
            currentRecord = com.bookclub.app.core.product.userbook.ReadingRecord(
                id = "record-1",
                userBookId = "book-1",
                status = "reading",
                book = CatalogBook(id = "catalog-1", title = "The Book"),
            ),
            history = emptyList(),
        )

        assertTrue(bookMenuShowsRemoveSeparator(bookMenuActions(entry)))
    }

    @Test
    fun pageJumpsUseTheOrderedOffsetsAndClampToBookBounds() {
        assertEquals(listOf(-10, -5, -1, 1, 5, 10), bookPageJumpOffsets)
        assertEquals(0, pageAfterJump(3, -10, 100))
        assertEquals(100, pageAfterJump(96, 10, 100))
        assertEquals(0, pageAfterJump(0, -1, 0))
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

    @Test
    fun clubVaultNoteDefaultsToCurrentEligibleClubBookOnly() {
        val options = listOf(
            ClubBookAudienceOption("club-a", "Readers", "club-book-a", "catalog-1"),
        )

        assertEquals(
            UserBookAnnotationAudience.selectedClubs(listOf("club-book-a")),
            defaultClubVaultNoteAudience(options, "club-book-a"),
        )
        assertEquals(
            UserBookAnnotationAudience.AllClubs,
            defaultClubVaultNoteAudience(options, "club-book-closed"),
        )
        assertEquals(
            UserBookAnnotationAudience.AllClubs,
            defaultClubVaultNoteAudience(emptyList(), "club-book-a"),
        )
    }

    private fun entryWith(vararg annotations: UserBookAnnotation) = LibraryEntry(
        userBook = UserBook(
            id = "book-1",
            book = CatalogBook(id = "catalog-1", title = "The Book"),
            annotations = annotations.toList(),
        ),
        currentRecord = null,
        history = emptyList(),
    )

    @Test
    fun notesListExcludesReviewsAndExposesTheSingleReview() {
        val entry = entryWith(
            UserBookAnnotation("a-1", "book-1", text = "note one"),
            UserBookAnnotation("a-2", "book-1", text = "my review", kind = AnnotationKind.REVIEW),
            UserBookAnnotation("a-3", "book-1", text = "note two"),
        )

        assertEquals(listOf("note one", "note two"), entry.notes)
        assertEquals("a-2", entry.reviewAnnotation?.annotationId)
    }

    @Test
    fun reviewOptionIsOfferedOnlyWhileNoReviewExists() {
        assertEquals(null, entryWith(UserBookAnnotation("a-1", "book-1", text = "n")).reviewAnnotation)
        assertTrue(
            entryWith(
                UserBookAnnotation("a-2", "book-1", text = "r", kind = AnnotationKind.REVIEW),
            ).reviewAnnotation != null,
        )
    }
}
