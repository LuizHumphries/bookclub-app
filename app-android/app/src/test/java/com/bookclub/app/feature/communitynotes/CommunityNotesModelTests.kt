package com.bookclub.app.feature.communitynotes

import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiErrorCode
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.feature.communitynotes.models.CommunityNote
import com.bookclub.app.feature.communitynotes.models.CommunityNotesPage
import com.bookclub.app.feature.communitynotes.state.CommunityNotesModel
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CommunityNotesModelTests {
    @Test fun reloadRejectsTheOlderPageAndDeduplicatesByAnonymousNoteID() = runTest {
        val held = CompletableDeferred<CommunityNotesPage>()
        var calls = 0
        val model = CommunityNotesModel("book") { _, page, limit ->
            assertEquals(1, page); assertEquals(5, limit)
            if (++calls == 1) held.await() else response(1, 3, "new", "new", "second")
        }
        launch { model.reload() }; runCurrent()
        model.reload()
        held.complete(response(1, 1, "old")); runCurrent()
        assertEquals(listOf("new", "second"), model.notes.map { it.noteID })
        assertEquals(model.notes, model.sheetNotes)
        assertEquals(CommunityNotesModel.Phase.Loaded, model.phase)
    }

    @Test fun reopeningUsesCachedPageOneAndRejectsThePreviousSheetsHeldResponse() = runTest {
        val held = CompletableDeferred<CommunityNotesPage>()
        var calls = 0
        val model = CommunityNotesModel("book") { _, page, _ ->
            calls++
            if (page == 1) response(1, 10, "first") else held.await()
        }
        model.reload()
        launch { model.showSheetPage(2) }; runCurrent()
        assertTrue(model.isLoadingSheet)
        model.resetSheet()
        assertFalse(model.isLoadingSheet)
        assertEquals(2, calls)
        held.complete(response(2, 10, "late")); runCurrent()
        assertEquals(1, model.sheetPage)
        assertEquals(listOf("first"), model.sheetNotes.map { it.noteID })
        assertEquals(listOf("first"), model.notes.map { it.noteID })
    }

    @Test fun sheetFailureKeepsTheLastPageAndNotFoundClearsBothProjections() = runTest {
        var error: Exception? = null
        val model = CommunityNotesModel("book") { _, page, _ ->
            error?.let { throw it }
            response(page, 10, "first")
        }
        model.reload()
        error = IOException("offline")
        model.showSheetPage(2)
        assertTrue(model.sheetFailed)
        assertEquals(1, model.sheetPage)
        assertEquals(listOf("first"), model.sheetNotes.map { it.noteID })
        error = ApiCallException(ApiFailure.UnexpectedStatus(404, ApiErrorCode("NOT_FOUND"), null))
        model.showSheetPage(2)
        assertEquals(CommunityNotesModel.Phase.NotFound, model.phase)
        assertTrue(model.notes.isEmpty()); assertTrue(model.sheetNotes.isEmpty())
        assertFalse(model.hasNextPage); assertFalse(model.sheetHasNextPage)
        assertFalse(model.isLoadingSheet)
    }

    @Test fun aSmallerTotalClampsTheDisplayedPageWithoutChangingTheInlinePreview() = runTest {
        val model = CommunityNotesModel("book") { _, page, _ ->
            if (page == 1) response(1, 15, "first") else response(3, 1, "remaining")
        }
        model.reload(); model.showSheetPage(3)
        assertEquals(1, model.sheetPage)
        assertEquals(1, model.sheetPageCount)
        assertEquals(listOf("remaining"), model.sheetNotes.map { it.noteID })
        assertEquals(listOf("first"), model.notes.map { it.noteID })
    }

    @Test fun overlappingSheetRequestsAreCoalescedAndEndpointPageLimitIsEnforced() = runTest {
        val held = CompletableDeferred<CommunityNotesPage>()
        var calls = 0
        val model = CommunityNotesModel("book") { _, page, _ ->
            calls++
            if (page == 1) response(1, Int.MAX_VALUE, "first") else held.await()
        }
        model.reload()
        assertEquals(1_000, model.sheetPageCount)
        model.showSheetPage(1_001)
        assertEquals(1, calls)
        launch { model.showSheetPage(2) }; runCurrent()
        model.showSheetPage(3)
        assertEquals(2, calls)
        held.complete(response(2, 20, "second")); runCurrent()
        assertEquals(2, model.sheetPage)
        assertFalse(model.isLoadingSheet)
    }

    private fun response(page: Int, total: Int, vararg ids: String) = CommunityNotesPage(
        page, 5, page * 5 < total, total.toLong(),
        ids.map { CommunityNote(it, "Anonymous review", false, "2026-10-26T00:00:00Z", "2026-10-26T00:00:00Z") })
}
