package com.bookclub.app.feature.libraryimport.store

import android.content.ContentResolver
import android.net.Uri
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.settings.AppPreferences
import com.bookclub.app.feature.libraryimport.models.LibraryImportRow
import com.bookclub.app.feature.libraryimport.models.LibraryImportRowAction
import com.bookclub.app.feature.libraryimport.models.LibraryImportRowsPage
import com.bookclub.app.feature.libraryimport.models.LibraryImportSnapshot
import com.bookclub.app.feature.libraryimport.services.LibraryImportServing
import com.bookclub.app.feature.search.models.BookSearchItem
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LibraryImportUiState(
    val snapshot: LibraryImportSnapshot? = null,
    val rows: List<LibraryImportRow> = emptyList(),
    val hasNextPage: Boolean = false,
    val isUploading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoadingRows: Boolean = false,
    val workingRowID: String? = null,
    val error: String? = null,
    val rowsFailed: Boolean = false,
    val results: List<BookSearchItem> = emptyList(),
    val isSearching: Boolean = false,
    val searchFailed: Boolean = false,
    val canRetryUpload: Boolean = false,
)

private data class PickerAttempt(val id: String, val sessionID: String)

/** Session-fenced Goodreads upload, progress, review paging, and edition resolution. */
internal class LibraryImportStore(
    private val service: LibraryImportServing,
    private val session: () -> String?,
    private val accountID: () -> String?,
    private val preferences: AppPreferences,
    private val scope: CoroutineScope,
    private val search: suspend (String) -> List<BookSearchItem>,
    private val onLibraryChanged: suspend () -> Boolean,
    private val onPerkRejected: suspend () -> Unit,
) {
    private val mutableState = MutableStateFlow(LibraryImportUiState())
    val state: StateFlow<LibraryImportUiState> = mutableState
    private var generation = 0L
    private var rowsGeneration = 0L
    private var searchGeneration = 0L
    private var picker: PickerAttempt? = null
    private var selectedBytes: ByteArray? = null
    private var reconciledImportedRows = 0
    private var nextPage = 1
    private var isVisible = false
    private var polling: Job? = null

    val uiState: LibraryImportUiState get() = mutableState.value

    /** Captured before the native SAF picker is presented. */
    fun beginFileSelection(): String? {
        val scopeID = session() ?: return null
        if (uiState.isUploading || uiState.isRefreshing || uiState.workingRowID != null) return null
        selectedBytes = null
        val id = java.util.UUID.randomUUID().toString()
        picker = PickerAttempt(id, scopeID)
        updateState { it.copy(error = null, canRetryUpload = false) }
        return id
    }

    /** Matching nil attempt clears a retryable in-memory upload when the route disappears. */
    fun cancelFileSelection(attempt: String?) {
        if (picker?.id != attempt) return
        if (attempt != null && picker?.sessionID != session()) return
        picker = null
        selectedBytes = null
        updateState { it.copy(canRetryUpload = false) }
    }

    /** Reads only four MiB plus one overflow byte; URI permissions are never persisted. */
    suspend fun readSelectedFile(uri: Uri, attempt: String, resolver: ContentResolver) {
        val captured = picker?.takeIf { it.id == attempt } ?: return
        if (captured.sessionID != session()) return
        val data = try {
            withContext(Dispatchers.IO) {
                resolver.openInputStream(uri)?.use { input ->
                    val output = ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    while (output.size() <= maximumFileBytes) {
                        val remaining = maximumFileBytes + 1 - output.size()
                        if (remaining <= 0) break
                        val read = input.read(buffer, 0, minOf(buffer.size, remaining))
                        if (read < 0) break
                        output.write(buffer, 0, read)
                    }
                    output.toByteArray()
                } ?: throw IllegalStateException("file could not be opened")
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Throwable) {
            if (picker?.id == attempt && session() == captured.sessionID) {
                picker = null
                updateState { it.copy(error = "file_read") }
            }
            return
        }
        if (picker?.id != attempt || session() != captured.sessionID) return
        picker = null
        if (data.size > maximumFileBytes) {
            selectedBytes = null
            updateState { it.copy(error = "file_size") }
            return
        }
        selectedBytes = data
        retryUpload()
    }

    /** An ambiguous 503 keeps the same bytes in memory for explicit retry only. */
    suspend fun retryUpload() {
        val data = selectedBytes ?: return
        val scopeID = session() ?: return
        val account = accountID() ?: return
        if (uiState.isUploading || uiState.workingRowID != null) return
        generation += 1L
        val token = generation
        updateState { it.copy(isUploading = true, isRefreshing = false, error = null, canRetryUpload = false) }
        try {
            val value = service.upload(data)
            if (!isCurrent(scopeID, token)) return
            selectedBytes = null
            accept(value, account, scopeID, token)
            if (isCurrent(scopeID, token)) {
                loadRows(reset = true)
                restartPolling()
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            if (!isCurrent(scopeID, token)) return
            val status = error.statusCode()
            if (status in 400..499 && status != 429) {
                selectedBytes = null
                updateState { it.copy(error = "file_invalid", canRetryUpload = false) }
            } else {
                updateState { it.copy(error = "upload", canRetryUpload = selectedBytes != null) }
            }
            handlePerk(error)
        } finally {
            if (isCurrent(scopeID, token)) updateState { it.copy(isUploading = false) }
        }
    }

    fun setVisible(visible: Boolean) {
        isVisible = visible
        if (visible) restartPolling() else {
            polling?.cancel()
            polling = null
            clearSearch()
        }
    }

    suspend fun restore() {
        if (uiState.snapshot != null) {
            refresh()
            return
        }
        val account = accountID() ?: return
        val id = preferences.lastLibraryImportID(account) ?: return
        refresh(id)
    }

    suspend fun refresh(id: String? = null) {
        val account = accountID() ?: return
        if (uiState.isUploading || uiState.workingRowID != null) return
        val importID = id ?: uiState.snapshot?.id ?: return
        val scopeID = session() ?: return
        generation += 1L
        val token = generation
        updateState { it.copy(isRefreshing = true, error = null) }
        try {
            val value = service.getImport(importID)
            if (!isCurrent(scopeID, token)) return
            accept(value, account, scopeID, token)
            if (!isCurrent(scopeID, token)) return
            if (value.unmatchedRows > 0) loadRows(reset = true)
            if (isCurrent(scopeID, token)) restartPolling()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            if (!isCurrent(scopeID, token)) return
            updateState { it.copy(error = "status") }
            if (error.statusCode() == 404) {
                preferences.removeLibraryImportID(account)
                rowsGeneration += 1L
                nextPage = 1
                clearSearch()
                updateState { it.copy(snapshot = null, rows = emptyList(), hasNextPage = false, isLoadingRows = false, rowsFailed = false) }
            }
            handlePerk(error)
        } finally {
            if (isCurrent(scopeID, token)) updateState { it.copy(isRefreshing = false) }
        }
    }

    suspend fun loadRows(reset: Boolean) {
        val account = accountID() ?: return
        val importID = uiState.snapshot?.id ?: return
        if (reset) {
            rowsGeneration += 1L
            nextPage = 1
        } else if (uiState.isLoadingRows || !uiState.hasNextPage) return
        val scopeID = session() ?: return
        val token = rowsGeneration
        val page = nextPage
        updateState { it.copy(isLoadingRows = true, rowsFailed = false) }
        try {
            val value = service.rows(importID, page)
            if (!isCurrent(scopeID) || rowsGeneration != token || uiState.snapshot?.id != importID) return
            installRows(value, reset)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            if (!isCurrent(scopeID) || rowsGeneration != token) return
            updateState { it.copy(rowsFailed = true) }
            handlePerk(error)
        } finally {
            if (isCurrent(scopeID) && rowsGeneration == token) updateState { it.copy(isLoadingRows = false) }
        }
    }

    suspend fun updateRow(row: LibraryImportRow, item: BookSearchItem? = null) {
        val current = uiState
        val account = accountID() ?: return
        val importID = current.snapshot?.id ?: return
        if (current.isUploading || current.isRefreshing || current.workingRowID != null ||
            current.rows.none { it.id == row.id } || (item != null && !item.isAddable)
        ) return
        val scopeID = session() ?: return
        generation += 1L
        val token = generation
        rowsGeneration += 1L
        updateState { it.copy(isLoadingRows = false, workingRowID = row.id, error = null) }
        try {
            val action = item?.let(LibraryImportRowAction::resolve) ?: LibraryImportRowAction.skip
            val value = service.updateRow(importID, row.id, action)
            if (!isCurrent(scopeID, token)) return
            accept(value, account, scopeID, token)
            if (!isCurrent(scopeID, token)) return
            loadRows(reset = true)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            if (!isCurrent(scopeID, token)) return
            updateState { it.copy(error = "resolve") }
            handlePerk(error)
            if (isCurrent(scopeID, token)) {
                updateState { it.copy(workingRowID = null) }
                refresh()
                loadRows(reset = true)
            }
        } finally {
            if (isCurrent(scopeID, token)) {
                updateState { it.copy(workingRowID = null) }
                restartPolling()
            }
        }
    }

    suspend fun searchEditions(query: String) {
        val scopeID = session() ?: return
        searchGeneration += 1L
        val token = searchGeneration
        updateState { it.copy(isSearching = true, searchFailed = false, results = emptyList()) }
        try {
            delay(300)
            if (!isCurrent(scopeID) || searchGeneration != token) return
            val values = search(query).filter(BookSearchItem::isAddable)
            if (isCurrent(scopeID) && searchGeneration == token) updateState { it.copy(results = values) }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Throwable) {
            if (isCurrent(scopeID) && searchGeneration == token) {
                updateState { it.copy(results = emptyList(), searchFailed = true) }
            }
        } finally {
            if (isCurrent(scopeID) && searchGeneration == token) updateState { it.copy(isSearching = false) }
        }
    }

    fun clearSearch() {
        searchGeneration += 1L
        updateState { it.copy(results = emptyList(), isSearching = false, searchFailed = false) }
    }

    fun clearForSessionLoss() {
        generation += 1L
        rowsGeneration += 1L
        clearSearch()
        polling?.cancel()
        polling = null
        picker = null
        selectedBytes = null
        isVisible = false
        reconciledImportedRows = 0
        nextPage = 1
        mutableState.value = LibraryImportUiState()
    }

    fun removeRecoveryID(accountID: String) = preferences.removeLibraryImportID(accountID)

    private suspend fun accept(value: LibraryImportSnapshot, account: String, scopeID: String, token: Long) {
        if (!isCurrent(scopeID, token)) return
        if (uiState.snapshot?.id != value.id) {
            rowsGeneration += 1L
            nextPage = 1
            reconciledImportedRows = 0
            clearSearch()
            updateState { it.copy(rows = emptyList(), hasNextPage = false, isLoadingRows = false) }
        }
        updateState { it.copy(snapshot = value) }
        preferences.setLibraryImportID(account, value.id)
        if (value.unmatchedRows == 0) {
            rowsGeneration += 1L
            updateState { it.copy(rows = emptyList(), hasNextPage = false, isLoadingRows = false) }
        }
        if (value.importedRows > reconciledImportedRows) {
            val refreshed = onLibraryChanged()
            if (!isCurrent(scopeID, token) || uiState.snapshot?.id != value.id) return
            if (refreshed) reconciledImportedRows = value.importedRows
            else updateState { it.copy(error = "reconcile") }
        }
    }

    private fun installRows(value: LibraryImportRowsPage, reset: Boolean) {
        updateState { current ->
            val rows = if (reset) value.items else {
                val known = current.rows.mapTo(mutableSetOf(), LibraryImportRow::id)
                current.rows + value.items.filterNot { it.id in known }
            }
            current.copy(rows = rows, hasNextPage = value.hasNextPage)
        }
        nextPage = value.page + 1
    }

    private suspend fun handlePerk(error: Throwable) {
        if (error.apiCode() == "PERK_REQUIRED") {
            selectedBytes = null
            updateState { it.copy(canRetryUpload = false) }
            onPerkRejected()
        }
    }

    private fun restartPolling() {
        polling?.cancel()
        polling = null
        if (!isVisible || uiState.snapshot?.isProcessing != true) return
        val scopeID = session() ?: return
        polling = scope.launch {
            while (true) {
                delay(PollingIntervalMillis)
                if (!isVisible || !isCurrent(scopeID) || uiState.snapshot?.isProcessing != true) return@launch
                if (!uiState.isRefreshing && uiState.workingRowID == null) refresh()
            }
        }
    }

    private fun isCurrent(scopeID: String, token: Long? = null): Boolean =
        session() == scopeID && (token == null || generation == token)

    private fun updateState(transform: (LibraryImportUiState) -> LibraryImportUiState) {
        mutableState.update(transform)
    }

    private fun Throwable.apiCode(): String? =
        ((this as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue

    private fun Throwable.statusCode(): Int? =
        ((this as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.status

    companion object {
        const val maximumFileBytes = 4 * 1024 * 1024
        const val PollingIntervalMillis = 2_000L
    }
}
