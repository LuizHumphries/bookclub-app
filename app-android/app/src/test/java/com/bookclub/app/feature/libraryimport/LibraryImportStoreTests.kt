package com.bookclub.app.feature.libraryimport

import android.content.ContextWrapper
import android.content.SharedPreferences
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.product.ProductRepositoryTestBase
import com.bookclub.app.core.settings.AppPreferences
import com.bookclub.app.feature.libraryimport.models.LibraryImportRow
import com.bookclub.app.feature.libraryimport.models.LibraryImportRowAction
import com.bookclub.app.feature.libraryimport.models.LibraryImportRowsPage
import com.bookclub.app.feature.libraryimport.models.LibraryImportSnapshot
import com.bookclub.app.feature.libraryimport.services.LibraryImportServing
import com.bookclub.app.feature.libraryimport.services.LibraryImportService
import com.bookclub.app.feature.libraryimport.store.LibraryImportStore
import com.bookclub.app.feature.libraryimport.store.LibraryImportUiState
import com.bookclub.app.feature.search.models.BookSearchItem
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import mockwebserver3.MockResponse
import okhttp3.OkHttpClient

class LibraryImportStoreTests : ProductRepositoryTestBase() {
    @Test
    fun uploadSendsOnlyTheCSVPartAndAcceptsTheQueued202Body() = runBlocking {
        val csv = "Title,Author\nSynthetic,Reader"
        server.enqueue(MockResponse.Builder().code(202).body(importBody("queued")).build())
        val service = LibraryImportService(ApiClient(server.url("/"), OkHttpClient(), credentials))

        val accepted = service.upload(csv.toByteArray())

        assertEquals("job-1", accepted.id)
        assertEquals("queued", accepted.status)
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/v1/imports", request.url.encodedPath)
        assertTrue(requireNotNull(request.headers["Content-Type"]).startsWith("multipart/form-data;"))
        val body = requireNotNull(request.body).utf8()
        assertTrue(body.contains("name=\"file\"; filename=\"goodreads.csv\""))
        assertTrue(body.contains("Content-Type: text/csv"))
        assertTrue(body.contains(csv))
        assertEquals(1, Regex("Content-Disposition: form-data; name=\"").findAll(body).count())
    }

    @Test
    fun ambiguous503RemainsAStatusFailureForExplicitRetry() = runBlocking {
        server.enqueue(MockResponse.Builder().code(503).body("""{"code":"SERVICE_UNAVAILABLE","message":"try later"}""").build())
        val service = LibraryImportService(ApiClient(server.url("/"), OkHttpClient(), credentials))

        val failure = runCatching { service.upload("Title\nSynthetic".toByteArray()) }.exceptionOrNull()

        assertTrue(failure is ApiCallException)
        val status = (failure as ApiCallException).failure as ApiFailure.UnexpectedStatus
        assertEquals(503, status.status)
        assertEquals("SERVICE_UNAVAILABLE", status.code?.rawValue)
        assertEquals("POST", server.takeRequest().method)
    }

    @Test
    fun partialImportReconcilesLibraryAndRetriesFailedCanonicalRefresh() = runBlocking {
        val service = ImportFixture()
        var attempts = 0
        val fixture = createStore(service, onLibraryChanged = { ++attempts > 1 })
        try {
            fixture.store.refresh("job-1")
            assertEquals("reconcile", fixture.store.uiState.error)
            assertEquals(1, attempts)

            fixture.store.refresh()
            assertEquals(2, attempts)
            assertNull(fixture.store.uiState.error)
            assertEquals(1, fixture.store.uiState.snapshot?.importedRows)
        } finally {
            fixture.scope.cancel()
        }
    }

    @Test
    fun everySuccessfulRowMutationReloadsShrinkingPageOne() = runBlocking {
        val service = ImportFixture()
        val fixture = createStore(service)
        try {
            fixture.store.refresh("job-1")
            fixture.store.loadRows(reset = false)
            assertEquals(listOf(1, 2), service.requestedPages)
            assertEquals(listOf("row-1", "row-2"), fixture.store.uiState.rows.map(LibraryImportRow::id))

            fixture.store.updateRow(fixture.store.uiState.rows.first())

            assertEquals(listOf(1, 2, 1), service.requestedPages)
            assertEquals(listOf("row-2"), fixture.store.uiState.rows.map(LibraryImportRow::id))
            assertEquals(listOf("skip"), service.actions.map(LibraryImportRowAction::action))
            assertNull(fixture.store.uiState.workingRowID)
        } finally {
            fixture.scope.cancel()
        }
    }

    @Test
    fun switchingToANewJobClearsOldRowsEvenIfNewPageFails() = runBlocking {
        val service = ImportFixture()
        val fixture = createStore(service)
        try {
            fixture.store.refresh("job-1")
            assertEquals(listOf("row-1"), fixture.store.uiState.rows.map(LibraryImportRow::id))

            service.nextSnapshot = snapshot(id = "job-2", imported = 0, unmatched = 2)
            service.failRows = true
            fixture.store.refresh("job-2")

            assertEquals("job-2", fixture.store.uiState.snapshot?.id)
            assertTrue(fixture.store.uiState.rows.isEmpty())
            assertFalse(fixture.store.uiState.hasNextPage)
            assertTrue(fixture.store.uiState.rowsFailed)
        } finally {
            fixture.scope.cancel()
        }
    }

    @Test
    fun heldOldSessionResponseCannotPersistOrPublishAnImport() = runBlocking {
        var sessionID: String? = "a:1"
        val started = CompletableDeferred<Unit>()
        val held = CompletableDeferred<LibraryImportSnapshot>()
        val service = ImportFixture().apply {
            onGet = {
                started.complete(Unit)
                held.await()
            }
        }
        val fixture = createStore(service, session = { sessionID })
        val refresh = async { fixture.store.refresh("job-old") }
        withTimeout(2_000) { started.await() }

        sessionID = "b:2"
        fixture.store.clearForSessionLoss()
        held.complete(snapshot(id = "job-old", imported = 1, unmatched = 1))
        refresh.await()

        assertNull(fixture.store.uiState.snapshot)
        assertNull(fixture.preferences.lastLibraryImportID("a"))
        assertFalse(fixture.store.uiState.isRefreshing)
        fixture.scope.cancel()
    }

    @Test
    fun missingOwnerJobClearsPagingAndRejectsLateRowsAndSearch() = runBlocking {
        val heldRows = CompletableDeferred<LibraryImportRowsPage>()
        val rowsStarted = CompletableDeferred<Unit>()
        val heldSearch = CompletableDeferred<List<BookSearchItem>>()
        val searchStarted = CompletableDeferred<Unit>()
        val statusStarted = CompletableDeferred<Unit>()
        val missingStatus = CompletableDeferred<LibraryImportSnapshot>()
        val service = ImportFixture()
        val fixture = createStore(service, search = {
            searchStarted.complete(Unit)
            heldSearch.await()
        })
        try {
            fixture.store.refresh("job-1")
            val oldRow = fixture.store.uiState.rows.first()
            assertTrue(fixture.store.uiState.hasNextPage)
            service.onRows = {
                rowsStarted.complete(Unit)
                heldRows.await()
            }
            val rows = async { fixture.store.loadRows(reset = false) }
            withTimeout(2_000) { rowsStarted.await() }
            val search = async { fixture.store.searchEditions("old title") }
            withTimeout(2_000) { searchStarted.await() }
            service.onGet = {
                statusStarted.complete(Unit)
                missingStatus.await()
            }
            val refresh = async { fixture.store.refresh() }
            withTimeout(2_000) { statusStarted.await() }
            missingStatus.completeExceptionally(ApiCallException(ApiFailure.UnexpectedStatus(404, null, "missing")))
            refresh.await()
            val missing = fixture.store.uiState
            assertNull(missing.snapshot)
            assertTrue(missing.rows.isEmpty())
            assertFalse(missing.hasNextPage)
            assertFalse(missing.isLoadingRows)
            assertFalse(missing.rowsFailed)
            assertFalse(missing.canRetryUpload)
            assertTrue(missing.results.isEmpty())
            assertFalse(missing.isSearching)
            assertFalse(missing.searchFailed)
            assertNull(fixture.preferences.lastLibraryImportID("a"))
            heldRows.complete(LibraryImportRowsPage(listOf(oldRow), 2, 20, true))
            heldSearch.completeExceptionally(IllegalStateException("old search failed"))
            rows.await(); search.await()
            assertTrue(fixture.store.uiState.rows.isEmpty())
            assertFalse(fixture.store.uiState.hasNextPage)
            assertFalse(fixture.store.uiState.isLoadingRows)
            assertFalse(fixture.store.uiState.searchFailed)
            assertFalse(fixture.store.uiState.isSearching)
        } finally {
            heldRows.cancel()
            heldSearch.cancel()
            missingStatus.cancel()
            fixture.scope.cancel()
        }
    }

    @Test
    fun resolverSearchOnlyPublishesAddableProviderResults() = runBlocking {
        val fixture = createStore(
            ImportFixture(),
            search = {
                listOf(
                    book("google_books", "provider"),
                    book("manual", "manual"),
                    book("open_library", "no-id", externalId = null),
                )
            },
        )
        try {
            fixture.store.searchEditions("title")
            withTimeout(2_000) { fixture.store.state.first { !it.isSearching } }
            assertEquals(listOf("provider"), fixture.store.uiState.results.map(BookSearchItem::id))
            assertFalse(fixture.store.uiState.searchFailed)
        } finally {
            fixture.scope.cancel()
        }
    }

    @Test
    fun processingPollsOnlyWhileVisible() = runBlocking {
        val service = ImportFixture().apply {
            nextSnapshot = snapshot(id = "job-1", status = "processing", imported = 0, unmatched = 0)
        }
        val fixture = createStore(service)
        try {
            fixture.store.setVisible(true)
            fixture.store.refresh("job-1")
            delay(LibraryImportStore.PollingIntervalMillis + 250)
            assertTrue("Visible processing import should poll status", service.getCount.get() > 1)

            fixture.store.setVisible(false)
            val afterBackground = service.getCount.get()
            delay(LibraryImportStore.PollingIntervalMillis + 250)
            assertEquals(afterBackground, service.getCount.get())
        } finally {
            fixture.store.clearForSessionLoss()
            fixture.scope.cancel()
        }
    }

    private fun createStore(
        service: ImportFixture,
        session: () -> String? = { "a:1" },
        accountID: () -> String? = { "a" },
        search: suspend (String) -> List<BookSearchItem> = { emptyList() },
        onLibraryChanged: suspend () -> Boolean = { true },
    ): Fixture {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val preferences = AppPreferences(PreferencesContext())
        val store = LibraryImportStore(
            service = service,
            session = session,
            accountID = accountID,
            preferences = preferences,
            scope = scope,
            search = search,
            onLibraryChanged = onLibraryChanged,
            onPerkRejected = {},
        )
        return Fixture(store, scope, preferences)
    }

    private fun book(source: String, id: String, externalId: String? = id) = BookSearchItem(
        bookID = id,
        source = BookSearchItem.Source.fromWire(source),
        externalId = externalId,
        title = id,
    )

    private data class Fixture(
        val store: LibraryImportStore,
        val scope: CoroutineScope,
        val preferences: AppPreferences,
    )

    private class ImportFixture : LibraryImportServing {
        val requestedPages = CopyOnWriteArrayList<Int>()
        val actions = CopyOnWriteArrayList<LibraryImportRowAction>()
        val getCount = AtomicInteger()
        var nextSnapshot = snapshot("job-1", imported = 1, unmatched = 2)
        var failRows = false
        var onGet: suspend () -> LibraryImportSnapshot = { nextSnapshot }
        var onRows: (suspend () -> LibraryImportRowsPage)? = null
        private var pageOneReads = 0

        override suspend fun upload(data: ByteArray): LibraryImportSnapshot = nextSnapshot
        override suspend fun getImport(id: String): LibraryImportSnapshot {
            getCount.incrementAndGet()
            return onGet()
        }
        override suspend fun rows(id: String, page: Int): LibraryImportRowsPage {
            requestedPages += page
            if (failRows) throw IllegalStateException("rows unavailable")
            onRows?.let { return it() }
            val row = if (page == 2) "row-2" else {
                if (pageOneReads++ == 0) "row-1" else "row-2"
            }
            return LibraryImportRowsPage(
                items = listOf(LibraryImportRow(row, 1, row, "Reader", null, null, null, "read", "no_match")),
                page = page,
                limit = 1,
                hasNextPage = page == 1 && pageOneReads == 1,
            )
        }
        override suspend fun updateRow(
            importID: String,
            rowID: String,
            action: LibraryImportRowAction,
        ): LibraryImportSnapshot {
            actions += action
            nextSnapshot = nextSnapshot.copy(unmatchedRows = (nextSnapshot.unmatchedRows - 1).coerceAtLeast(0))
            return nextSnapshot
        }
    }

    private class PreferencesContext : ContextWrapper(null) {
        private val preferences = InMemorySharedPreferences()
        override fun getSharedPreferences(name: String, mode: Int): SharedPreferences = preferences
    }

    private class InMemorySharedPreferences : SharedPreferences {
        private val values = mutableMapOf<String, Any>()
        override fun contains(key: String) = key in values
        override fun getAll(): Map<String, *> = values.toMap()
        override fun getBoolean(key: String, defValue: Boolean) = values[key] as? Boolean ?: defValue
        override fun getFloat(key: String, defValue: Float) = values[key] as? Float ?: defValue
        override fun getInt(key: String, defValue: Int) = values[key] as? Int ?: defValue
        override fun getLong(key: String, defValue: Long) = values[key] as? Long ?: defValue
        override fun getString(key: String, defValue: String?) = values[key] as? String ?: defValue
        override fun getStringSet(key: String, defValues: MutableSet<String>?) =
            (values[key] as? Set<*>)?.filterIsInstance<String>()?.toMutableSet() ?: defValues
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) = Unit
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) = Unit
        override fun edit(): SharedPreferences.Editor = Editor()

        private inner class Editor : SharedPreferences.Editor {
            private val changes = mutableMapOf<String, Any?>()
            override fun clear() = apply { values.clear(); changes.clear() }
            override fun remove(key: String) = apply { changes[key] = null }
            override fun putBoolean(key: String, value: Boolean) = put(key, value)
            override fun putFloat(key: String, value: Float) = put(key, value)
            override fun putInt(key: String, value: Int) = put(key, value)
            override fun putLong(key: String, value: Long) = put(key, value)
            override fun putString(key: String, value: String?) = put(key, value)
            override fun putStringSet(key: String, values: MutableSet<String>?) = put(key, values?.toSet())
            override fun apply() { commit() }
            override fun commit(): Boolean {
                changes.forEach { (key, value) -> if (value == null) values.remove(key) else values[key] = value }
                return true
            }
            private fun put(key: String, value: Any?) = apply { changes[key] = value }
        }
    }

    companion object {
        private fun importBody(status: String) =
            """{"id":"job-1","source":"goodreads","status":"$status","totalRows":3,"processedRows":0,"importedRows":0,"skippedRows":0,"unmatchedRows":0,"failureCode":null,"createdAt":"2026-10-25T00:00:00Z","completedAt":null}"""

        private fun snapshot(
            id: String,
            status: String = "needs_review",
            imported: Int,
            unmatched: Int,
        ) = LibraryImportSnapshot(
            id = id,
            source = "goodreads",
            status = status,
            totalRows = 3,
            processedRows = 3,
            importedRows = imported,
            skippedRows = 0,
            unmatchedRows = unmatched,
            createdAt = "2026-10-25T00:00:00Z",
        )
    }
}
