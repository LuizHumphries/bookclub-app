package com.bookclub.app.ui

import com.bookclub.app.feature.userbook.models.APIBook
import com.bookclub.app.feature.userbook.models.APIReadingRecord
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.userbook.models.APIUserBook
import com.bookclub.app.feature.userbook.models.APIUserBookAnnotation
import com.bookclub.app.feature.userbook.models.UserBookAnnotationKind
import com.bookclub.app.feature.userbook.models.BookMenuAction
import com.bookclub.app.feature.userbook.models.bookMenuActions
import com.bookclub.app.feature.userbook.models.ReadingTransition
import com.bookclub.app.feature.userbook.models.bookPageJumpOffsets
import com.bookclub.app.feature.userbook.models.pageAfterJump
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class UserBookScreenTest {
    @Test
    fun pendingCorrectionKeepsUndoReachableWhenCurrentRecordIsMissing() {
        val entry = LibraryBook(
            userBook = APIUserBook(
                id = "book-1",
                book = APIBook(id = "catalog-1", title = "The Book"),
            ),
            record = null,
            history = emptyList(),
        )

        val actions = bookMenuActions(entry, hasPendingCompletionCorrection = true)

        assertEquals(listOf(BookMenuAction.DidNotFinish), actions)
    }

    @Test
    fun wantToReadBookWithoutCorrectionDoesNotExposeUndo() {
        val entry = LibraryBook(
            userBook = APIUserBook(
                id = "book-1",
                book = APIBook(id = "catalog-1", title = "The Book"),
            ),
            record = null,
            history = emptyList(),
        )

        assertEquals(emptyList<BookMenuAction>(), bookMenuActions(entry))
    }

    @Test
    fun lifecycleActionsFollowTheCurrentReadingStatus() {
        val entry = LibraryBook(
            userBook = APIUserBook(
                id = "book-1",
                book = APIBook(id = "catalog-1", title = "The Book"),
            ),
            record = com.bookclub.app.feature.userbook.models.APIReadingRecord(
                id = "record-1",
                userBookId = "book-1",
                status = com.bookclub.app.feature.userbook.models.ReadingStatus.reading,
                book = APIBook(id = "catalog-1", title = "The Book"),
            ),
            history = emptyList(),
        )

        assertEquals(
            listOf(
                BookMenuAction.Move(ReadingTransition.pause),
                BookMenuAction.Move(ReadingTransition.complete),
                BookMenuAction.Move(ReadingTransition.abandon),
            ),
            bookMenuActions(entry),
        )
    }

    @Test
    fun pageJumpsUseTheOrderedOffsetsAndClampToBookBounds() {
        assertEquals(listOf(-10, -5, -1, 1, 5, 10), bookPageJumpOffsets)
        assertEquals(0, pageAfterJump(3, -10, 100))
        assertEquals(100, pageAfterJump(96, 10, 100))
        assertEquals(0, pageAfterJump(0, -1, 0))
    }

    private fun entryWith(vararg annotations: APIUserBookAnnotation) = LibraryBook(
        userBook = APIUserBook(
            id = "book-1",
            book = APIBook(id = "catalog-1", title = "The Book"),
            annotations = annotations.toList(),
        ),
        record = null,
        history = emptyList(),
    )

    @Test
    fun libraryExposesTheMigratedReview() {
        val entry = entryWith(
            APIUserBookAnnotation("a-1", "book-1", text = "my review", kind = UserBookAnnotationKind.REVIEW),
        )

        assertEquals("a-1", entry.reviewAnnotation?.annotationId)
    }

    @Test
    fun reviewOptionIsOfferedOnlyWhileNoReviewExists() {
        assertNull(entryWith().reviewAnnotation)
        assertNotNull(entryWith(APIUserBookAnnotation("a-2", "book-1", text = "r")).reviewAnnotation)
    }
}
