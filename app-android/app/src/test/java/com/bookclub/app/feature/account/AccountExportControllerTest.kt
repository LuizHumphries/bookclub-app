package com.bookclub.app.feature.account

import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.SessionState
import com.bookclub.app.app.SessionStore
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.product.accountexport.AccountExportApi
import com.bookclub.app.core.product.accountexport.AccountExportRequest
import com.bookclub.app.core.product.accountexport.AccountExportStatusResponse
import java.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class AccountExportControllerTest {
    @Test
    fun restoredCooldownPreventsASecondFormatRequest(): Unit = runBlocking {
        val cooldown = exportRequest(nextAllowedAt = Instant.now().plusSeconds(86_400).toString())
        val repository = FakeAccountExportApi(status = cooldown)
        val (store, scope) = store()
        try {
            val controller = AccountExportController(store, repository)

            controller.load()
            controller.request("json")

            assertEquals(cooldown, store.mutableState.value.product.account.accountExportRequest)
            assertEquals(0, repository.requestCount)
            assertFalse(store.mutableState.value.product.account.isLoadingAccountExport)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun lostPostResponseRefreshesTheServerCooldownBeforeEnablingAnotherRequest(): Unit = runBlocking {
        val cooldown = exportRequest(nextAllowedAt = Instant.now().plusSeconds(86_400).toString())
        val repository = FakeAccountExportApi(
            statusResponses = ArrayDeque(listOf(null, cooldown)),
            requestFailure = IllegalStateException("synthetic lost response"),
        )
        val (store, scope) = store()
        try {
            val controller = AccountExportController(store, repository)
            controller.load()
            assertNull(store.mutableState.value.product.account.accountExportRequest)

            controller.request("csv")

            assertEquals(1, repository.requestCount)
            assertEquals(cooldown, store.mutableState.value.product.account.accountExportRequest)
            assertNull(store.mutableState.value.product.account.accountExportError)
            assertFalse(store.mutableState.value.product.account.isRequestingAccountExport)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun responseFromAnEarlierSessionCannotReplaceTheCurrentAccountStatus(): Unit = runBlocking {
        val staleRequest = exportRequest(
            id = "10000000-0000-4000-8000-000000000009",
            nextAllowedAt = Instant.now().plusSeconds(86_400).toString(),
        )
        val requestGate = CompletableDeferred<AccountExportStatusResponse>()
        val repository = FakeAccountExportApi(requestResponse = { requestGate.await() })
        val (store, scope) = store()
        try {
            val controller = AccountExportController(store, repository)
            controller.request("json")
            assertEquals(1, repository.requestCount)

            store.sessionGeneration += 1
            store.mutableState.value = store.mutableState.value.copy(
                session = SessionState.Authenticated(AuthUser(id = "second-reader", emailVerified = true)),
            )
            requestGate.complete(AccountExportStatusResponse(staleRequest))

            assertNull(store.mutableState.value.product.account.accountExportRequest)
            assertNull(store.mutableState.value.product.account.accountExportError)
        } finally {
            scope.cancel()
        }
    }

    private fun store(): Pair<SessionStore, CoroutineScope> {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val state = BookclubUiState(
            session = SessionState.Authenticated(
                AuthUser(id = "reader", email = "reader@example.test", emailVerified = true),
            ),
        )
        return SessionStore(MutableStateFlow(state), scope) to scope
    }

    private fun exportRequest(
        id: String = "10000000-0000-4000-8000-000000000001",
        nextAllowedAt: String,
    ) = AccountExportRequest(
        id = id,
        format = "csv",
        status = "sent",
        requestedAt = "2026-10-22T10:00:00Z",
        nextAllowedAt = nextAllowedAt,
        completedAt = "2026-10-22T10:00:02Z",
        failureCode = null,
    )

    private class FakeAccountExportApi(
        status: AccountExportRequest? = null,
        statusResponses: ArrayDeque<AccountExportRequest?>? = null,
        private val requestFailure: Throwable? = null,
        private val requestResponse: suspend () -> AccountExportStatusResponse = {
            AccountExportStatusResponse(status)
        },
    ) : AccountExportApi {
        private val responses = statusResponses ?: ArrayDeque(listOf(status))
        var requestCount = 0
            private set

        override suspend fun getAccountExportStatus(): AccountExportStatusResponse =
            AccountExportStatusResponse(responses.removeFirstOrNull())

        override suspend fun requestAccountExport(
            format: String,
            mutationId: String,
        ): AccountExportStatusResponse {
            requestCount += 1
            requestFailure?.let { throw it }
            return requestResponse()
        }
    }
}
