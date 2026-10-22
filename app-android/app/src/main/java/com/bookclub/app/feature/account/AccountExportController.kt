package com.bookclub.app.feature.account

import com.bookclub.app.app.AccountExportError
import com.bookclub.app.app.SessionState
import com.bookclub.app.app.SessionStore
import com.bookclub.app.core.product.accountexport.AccountExportApi
import com.bookclub.app.core.product.accountexport.AccountExportRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.UUID

/** Account export lifecycle stays scoped to the active authenticated session. */
internal class AccountExportController(
    private val store: SessionStore,
    private val repository: AccountExportApi,
) {
    private data class PendingAttempt(
        val mutationId: String,
        val format: String,
        val previousRequestId: String?,
    )

    private var loadJob: Job? = null
    private var requestJob: Job? = null
    private var sessionGeneration: Long? = null
    private var operationGeneration = 0L
    private var pendingAttempt: PendingAttempt? = null

    fun load() {
        val generation = store.sessionGeneration
        prepareSession(generation)
        if (store.mutableState.value.session !is SessionState.Authenticated) return
        if (loadJob?.isActive == true || requestJob?.isActive == true) return

        operationGeneration += 1
        val operation = operationGeneration
        store.updateAccountState { it.copy(isLoadingAccountExport = true, accountExportError = null) }
        loadJob = store.scope.launch {
            try {
                val request = repository.getAccountExportStatus().request
                if (!isCurrent(generation, operation)) return@launch
                publishStatus(request)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                if (!isCurrent(generation, operation)) return@launch
                store.updateAccountState {
                    it.copy(
                        accountExportNeedsStatusRefresh = true,
                        accountExportError = if (pendingAttempt == null) {
                            AccountExportError.StatusUnavailable
                        } else {
                            AccountExportError.RequestFailed
                        },
                    )
                }
            } finally {
                if (isCurrent(generation, operation)) {
                    store.updateAccountState { it.copy(isLoadingAccountExport = false) }
                }
            }
        }
    }

    /** A single explicit GET. Processing requests never poll or create a new mutation. */
    fun refresh() = load()

    fun request(format: String) {
        if (format != "csv" && format != "json") return
        val generation = store.sessionGeneration
        prepareSession(generation)
        val state = store.mutableState.value
        val user = (state.session as? SessionState.Authenticated)?.user ?: return
        if (user.emailVerified != true) return
        if (requestJob?.isActive == true) return

        val currentRequest = state.product.account.accountExportRequest
        if (pendingAttempt != null || state.product.account.accountExportNeedsStatusRefresh) return
        if (currentRequest != null && currentRequest.status !in setOf("sent", "failed", "delivery_unknown")) return
        if (currentRequest?.nextAllowedAt?.let(::parseInstant)?.isAfter(Instant.now()) == true) return

        // Starting a newer mutation invalidates every earlier status read in this session.
        loadJob?.cancel()
        operationGeneration += 1
        val operation = operationGeneration
        val attempt = PendingAttempt(
            mutationId = UUID.randomUUID().toString(),
            format = format,
            previousRequestId = currentRequest?.id,
        )
        pendingAttempt = attempt
        store.updateAccountState {
            it.copy(
                isLoadingAccountExport = false,
                isRequestingAccountExport = true,
                accountExportNeedsStatusRefresh = false,
                accountExportError = null,
            )
        }
        requestJob = store.scope.launch {
            try {
                val request = repository.requestAccountExport(attempt.format, attempt.mutationId).request
                if (!isCurrent(generation, operation)) return@launch
                if (request != null) {
                    publishStatus(request)
                } else {
                    reconcile(attempt, generation, operation)
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                if (!isCurrent(generation, operation)) return@launch
                // The POST may have committed even if its response was lost. Keep this
                // UUID unresolved until an authenticated status read succeeds.
                reconcile(attempt, generation, operation)
            } finally {
                if (isCurrent(generation, operation)) {
                    store.updateAccountState { it.copy(isRequestingAccountExport = false) }
                }
            }
        }
    }

    private suspend fun reconcile(attempt: PendingAttempt, generation: Long, operation: Long) {
        try {
            val request = repository.getAccountExportStatus().request
            if (!isCurrent(generation, operation)) return
            publishStatus(request)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            if (!isCurrent(generation, operation)) return
            // Do not discard the logical attempt or enable a fresh UUID after two
            // ambiguous outcomes. The user can only retry the status GET.
            pendingAttempt = attempt
            store.updateAccountState {
                it.copy(
                    accountExportNeedsStatusRefresh = true,
                    accountExportError = AccountExportError.RequestFailed,
                )
            }
        }
    }

    private fun publishStatus(request: AccountExportRequest?) {
        val attempt = pendingAttempt
        pendingAttempt = null
        store.updateAccountState {
            it.copy(
                accountExportRequest = request,
                accountExportNeedsStatusRefresh = request?.let {
                    it.status == "processing" || it.status !in setOf("sent", "failed", "delivery_unknown")
                } ?: false,
                accountExportError = if (attempt != null && request?.id == attempt.previousRequestId) {
                    AccountExportError.RequestFailed
                } else {
                    null
                },
            )
        }
    }

    private fun prepareSession(generation: Long) {
        if (sessionGeneration == generation) return
        sessionGeneration = generation
        operationGeneration += 1
        loadJob?.cancel()
        requestJob?.cancel()
        pendingAttempt = null
        store.updateAccountState {
            it.copy(
                accountExportRequest = null,
                isLoadingAccountExport = false,
                isRequestingAccountExport = false,
                accountExportNeedsStatusRefresh = true,
                accountExportError = null,
            )
        }
    }

    private fun isCurrent(generation: Long, operation: Long): Boolean =
        generation == store.sessionGeneration && operation == operationGeneration

    private fun parseInstant(value: String): Instant? = runCatching { Instant.parse(value) }.getOrNull()
}
