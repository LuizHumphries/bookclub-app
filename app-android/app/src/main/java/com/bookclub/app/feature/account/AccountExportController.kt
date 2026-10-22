package com.bookclub.app.feature.account

import com.bookclub.app.app.AccountUiState
import com.bookclub.app.app.AccountExportError
import com.bookclub.app.app.SessionState
import com.bookclub.app.app.SessionStore
import com.bookclub.app.core.product.accountexport.AccountExportApi
import kotlinx.coroutines.CancellationException
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Account export lifecycle stays scoped to the active authenticated session. */
internal class AccountExportController(
    private val store: SessionStore,
    private val repository: AccountExportApi,
) {
    private var loadJob: Job? = null
    private var requestJob: Job? = null
    private var loadSessionGeneration: Long? = null
    private var requestSessionGeneration: Long? = null

    fun load() {
        if (store.mutableState.value.session !is SessionState.Authenticated) return
        val generation = store.sessionGeneration
        if (loadJob?.isActive == true && loadSessionGeneration == generation) return
        loadJob?.cancel()
        loadSessionGeneration = generation
        store.updateAccountState { it.copy(isLoadingAccountExport = true, accountExportError = null) }
        loadJob = store.scope.launch {
            try {
                val request = repository.getAccountExportStatus().request
                if (generation != store.sessionGeneration) return@launch
                store.updateAccountState {
                    it.copy(accountExportRequest = request, accountExportError = null)
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                if (generation != store.sessionGeneration) return@launch
                store.updateAccountState {
                    it.copy(accountExportError = AccountExportError.StatusUnavailable)
                }
            } finally {
                if (generation == store.sessionGeneration) {
                    store.updateAccountState { it.copy(isLoadingAccountExport = false) }
                }
            }
        }
    }

    fun request(format: String) {
        if (format != "csv" && format != "json") return
        val state = store.mutableState.value
        val user = (state.session as? SessionState.Authenticated)?.user ?: return
        if (user.emailVerified != true) return
        val generation = store.sessionGeneration
        if (requestJob?.isActive == true) {
            if (requestSessionGeneration == generation) return
            requestJob?.cancel()
        }
        val currentRequest = state.product.account.accountExportRequest
        if (currentRequest?.status == "processing") return
        if (currentRequest?.nextAllowedAt?.let(::parseInstant)?.isAfter(Instant.now()) == true) return

        val previousRequestId = currentRequest?.id
        requestSessionGeneration = generation
        store.updateAccountState {
            it.copy(isRequestingAccountExport = true, accountExportError = null)
        }
        requestJob = store.scope.launch {
            try {
                val request = repository.requestAccountExport(format, UUID.randomUUID().toString()).request
                if (generation != store.sessionGeneration) return@launch
                store.updateAccountState {
                    it.copy(
                        accountExportRequest = request,
                        accountExportError = if (request == null) AccountExportError.RequestFailed else null,
                    )
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                if (generation != store.sessionGeneration) return@launch
                // A lost POST response may still represent an accepted request. Read the
                // server-owned state before offering the action again.
                try {
                    val request = repository.getAccountExportStatus().request
                    if (generation != store.sessionGeneration) return@launch
                    store.updateAccountState {
                        it.copy(
                            accountExportRequest = request,
                            accountExportError = if (request?.id == previousRequestId) {
                                AccountExportError.RequestFailed
                            } else {
                                null
                            },
                        )
                    }
                } catch (_: Exception) {
                    if (generation != store.sessionGeneration) return@launch
                    store.updateAccountState {
                        it.copy(accountExportError = AccountExportError.RequestFailed)
                    }
                }
            } finally {
                if (generation == store.sessionGeneration) {
                    store.updateAccountState { it.copy(isRequestingAccountExport = false) }
                }
            }
        }
    }

    private fun parseInstant(value: String): Instant? = runCatching { Instant.parse(value) }.getOrNull()
}
