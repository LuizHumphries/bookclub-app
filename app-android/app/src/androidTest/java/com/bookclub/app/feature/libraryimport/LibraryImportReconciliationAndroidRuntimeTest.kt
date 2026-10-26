package com.bookclub.app.feature.libraryimport

import androidx.lifecycle.ViewModelStore
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bookclub.app.app.LIBRARY_IMPORT_ID
import com.bookclub.app.app.RECORD_ID
import com.bookclub.app.app.ReadingFixture
import com.bookclub.app.app.SessionState
import com.bookclub.app.app.SessionViewModel
import com.bookclub.app.app.USER_BOOK_ID
import com.bookclub.app.core.settings.AppPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Exercises import reconciliation through the real session owner and authenticated HTTP seam. */
@RunWith(AndroidJUnit4::class)
class LibraryImportReconciliationAndroidRuntimeTest {
    @Test
    fun importedCompletionRefreshesGoalDespiteLibraryFailureAndUnchangedCountRetriesLibrary() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val fixture = ReadingFixture(
            context = context,
            existingRecord = true,
            failCompletion = false,
            initialReadingGoalTarget = 12,
            includeReadingGoalResponses = true,
            includeLibraryImportResponses = true,
        )
        val owner = ViewModelStore()
        lateinit var viewModel: SessionViewModel
        instrumentation.runOnMainSync {
            viewModel = fixture.newViewModel()
            owner.put("library-import-reconciliation", viewModel)
        }
        try {
            withTimeout(20_000) {
                viewModel.state.first { state ->
                    state.session is SessionState.Authenticated &&
                        state.product.library.entries.any { it.id == USER_BOOK_ID } &&
                        !state.product.library.isInitialLoad && !state.product.library.isLoading
                }
            }
            val year = withContext(Dispatchers.Main) { viewModel.readingGoalStore.currentYear }
            withTimeout(20_000) {
                viewModel.state.first { state ->
                    state.product.readingGoal.viewsByYear[year]?.targetBooks == 12 &&
                        year !in state.product.readingGoal.loadingYears
                }
            }
            assertEquals(0, viewModel.state.value.product.readingGoal.viewsByYear[year]?.finishedCount)

            fixture.completeLibraryImport(year)
            fixture.setLibraryRefreshFailure(true)
            withContext(Dispatchers.Main) { viewModel.libraryImportStore.refresh(LIBRARY_IMPORT_ID) }

            assertEquals("reconcile", viewModel.libraryImportStore.uiState.error)
            assertEquals(1, viewModel.libraryImportStore.uiState.snapshot?.importedRows)
            assertTrue(viewModel.state.value.product.library.libraryLoadFailed)
            val refreshed = withTimeoutOrNull(5_000) {
                viewModel.state.first { state ->
                    state.product.readingGoal.viewsByYear[year]?.finishedCount == 1 &&
                        year !in state.product.readingGoal.loadingYears
                }
            }
            assertNotNull(
                "Committed import must update the goal even when Library reload fails; actual count=" +
                    viewModel.state.value.product.readingGoal.viewsByYear[year]?.finishedCount,
                refreshed,
            )
            val goal = requireNotNull(refreshed).product.readingGoal.viewsByYear[year]
            assertEquals(1, goal?.finishedCount)
            assertEquals(listOf(RECORD_ID), goal?.finishedBooks?.items?.map { it.readingRecordId })

            fixture.setLibraryRefreshFailure(false)
            val beforeRetry = fixture.requestCount("GET", "/v1/user-books")
            withContext(Dispatchers.Main) { viewModel.libraryImportStore.refresh() }

            assertEquals(1, viewModel.libraryImportStore.uiState.snapshot?.importedRows)
            assertNull(viewModel.libraryImportStore.uiState.error)
            assertFalse(viewModel.state.value.product.library.libraryLoadFailed)
            assertTrue(fixture.requestCount("GET", "/v1/user-books") > beforeRetry)
            assertEquals(1, viewModel.state.value.product.readingGoal.viewsByYear[year]?.finishedCount)
        } finally {
            instrumentation.runOnMainSync { owner.clear() }
            AppPreferences(context).removeLibraryImportID("reader-1")
            fixture.close()
        }
    }
}
