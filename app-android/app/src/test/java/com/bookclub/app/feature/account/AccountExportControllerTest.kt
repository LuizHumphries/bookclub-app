package com.bookclub.app.feature.account

import android.content.ContextWrapper
import android.content.SharedPreferences
import com.bookclub.app.app.AccountExportError
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.SessionState
import com.bookclub.app.app.SessionStore
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.product.accountexport.AccountExportApi
import com.bookclub.app.core.product.accountexport.AccountExportRequest
import com.bookclub.app.core.product.accountexport.AccountExportStatusResponse
import com.bookclub.app.core.product.ProductRepositoryTestBase
import com.bookclub.app.core.settings.AppPreferences
import java.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountExportControllerTest : ProductRepositoryTestBase() {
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
            assertEquals(0, repository.requestCalls.size)
            assertFalse(store.mutableState.value.product.account.isLoadingAccountExport)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun unknownExpiredStatusFailsClosedUntilAnAuthoritativeRefresh(): Unit = runBlocking {
        val unknown = exportRequest(
            status = "future_server_status",
            nextAllowedAt = "2000-01-01T00:00:00Z",
        )
        val failed = exportRequest(
            id = "10000000-0000-4000-8000-000000000026",
            status = "failed",
            nextAllowedAt = "2000-01-01T00:00:00Z",
        )
        val sent = exportRequest(
            id = "10000000-0000-4000-8000-000000000027",
            nextAllowedAt = Instant.now().plusSeconds(86_400).toString(),
        )
        val repository = FakeAccountExportApi(
            statusResponses = ArrayDeque(listOf(unknown, failed)),
            requestResponse = { _, _ -> AccountExportStatusResponse(sent) },
        )
        val (store, scope) = store()
        try {
            val controller = AccountExportController(store, repository)

            controller.load()
            assertTrue(store.mutableState.value.product.account.accountExportNeedsStatusRefresh)
            store.updateAccountState { it.copy(accountExportNeedsStatusRefresh = false) }
            controller.request("json")
            assertTrue(repository.requestCalls.isEmpty())

            controller.refresh()
            assertEquals("failed", store.mutableState.value.product.account.accountExportRequest?.status)
            assertFalse(store.mutableState.value.product.account.accountExportNeedsStatusRefresh)
            controller.request("json")

            assertEquals(1, repository.requestCalls.size)
            assertEquals(sent, store.mutableState.value.product.account.accountExportRequest)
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

            assertEquals(1, repository.requestCalls.size)
            assertEquals(cooldown, store.mutableState.value.product.account.accountExportRequest)
            assertNull(store.mutableState.value.product.account.accountExportError)
            assertFalse(store.mutableState.value.product.account.isRequestingAccountExport)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun failedPostAndStatusReadKeepOneMutationUntilManualRefreshSucceeds(): Unit = runBlocking {
        val cooldown = exportRequest(nextAllowedAt = Instant.now().plusSeconds(86_400).toString())
        val repository = FakeAccountExportApi(
            statusResponses = ArrayDeque(listOf(null, cooldown)),
            statusFailures = setOf(2),
            requestFailure = IllegalStateException("synthetic lost response"),
        )
        val (store, scope) = store()
        try {
            val controller = AccountExportController(store, repository)
            controller.load()
            controller.request("json")

            val firstMutationId = repository.requestCalls.single().second
            assertTrue(store.mutableState.value.product.account.accountExportNeedsStatusRefresh)
            assertEquals(AccountExportError.RequestFailed, store.mutableState.value.product.account.accountExportError)

            controller.request("csv")
            assertEquals(1, repository.requestCalls.size)
            assertEquals(firstMutationId, repository.requestCalls.single().second)

            controller.refresh()
            assertEquals(cooldown, store.mutableState.value.product.account.accountExportRequest)
            assertFalse(store.mutableState.value.product.account.accountExportNeedsStatusRefresh)
            assertEquals(1, repository.requestCalls.size)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun initialOfflineStatusMustRecoverBeforeRequestIsAllowed(): Unit = runBlocking {
        val sent = exportRequest(nextAllowedAt = Instant.now().plusSeconds(86_400).toString())
        val repository = FakeAccountExportApi(
            statusResponses = ArrayDeque(listOf(null, sent)),
            statusFailures = setOf(1),
            requestResponse = { _, _ -> AccountExportStatusResponse(sent) },
        )
        val (store, scope) = store()
        try {
            val controller = AccountExportController(store, repository)

            controller.load()
            assertTrue(store.mutableState.value.product.account.accountExportNeedsStatusRefresh)
            controller.request("csv")
            assertTrue(repository.requestCalls.isEmpty())

            controller.refresh()
            assertFalse(store.mutableState.value.product.account.accountExportNeedsStatusRefresh)
            controller.request("csv")

            assertEquals(1, repository.requestCalls.size)
            assertEquals(sent, store.mutableState.value.product.account.accountExportRequest)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun canceledOlderReadCannotOverwriteNewerSentPost(): Unit = runBlocking {
        val started = CompletableDeferred<Unit>()
        val oldRead = CompletableDeferred<AccountExportStatusResponse>()
        val sent = exportRequest(nextAllowedAt = Instant.now().plusSeconds(86_400).toString())
        val repository = FakeAccountExportApi(
            getHandler = { call ->
                if (call == 1) {
                    AccountExportStatusResponse(null)
                } else if (call == 2) {
                    started.complete(Unit)
                    withContext(NonCancellable) { oldRead.await() }
                } else {
                    AccountExportStatusResponse(null)
                }
            },
            requestHandler = { _, _ -> AccountExportStatusResponse(sent) },
        )
        val (store, scope) = store()
        try {
            val controller = AccountExportController(store, repository)
            controller.load()
            controller.load()
            started.await()

            controller.request("json")
            assertEquals(sent, store.mutableState.value.product.account.accountExportRequest)

            oldRead.complete(AccountExportStatusResponse(exportRequest(
                id = "10000000-0000-4000-8000-000000000009",
                status = "processing",
                nextAllowedAt = Instant.now().plusSeconds(86_400).toString(),
            )))
            assertEquals("sent", store.mutableState.value.product.account.accountExportRequest?.status)
            assertFalse(store.mutableState.value.product.account.accountExportNeedsStatusRefresh)
        } finally {
            oldRead.cancel()
            scope.cancel()
        }
    }

    @Test
    fun manualRefreshMovesProcessingToDeliveryUnknownWithoutAnotherPost(): Unit = runBlocking {
        val processing = exportRequest(status = "processing", nextAllowedAt = Instant.now().plusSeconds(86_400).toString())
        val unknown = exportRequest(status = "delivery_unknown", nextAllowedAt = Instant.now().plusSeconds(86_400).toString())
        val repository = FakeAccountExportApi(statusResponses = ArrayDeque(listOf(processing, unknown)))
        val (store, scope) = store()
        try {
            val controller = AccountExportController(store, repository)
            controller.load()

            assertTrue(store.mutableState.value.product.account.accountExportNeedsStatusRefresh)
            controller.refresh()

            assertEquals("delivery_unknown", store.mutableState.value.product.account.accountExportRequest?.status)
            assertFalse(store.mutableState.value.product.account.accountExportNeedsStatusRefresh)
            assertTrue(repository.requestCalls.isEmpty())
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
        val repository = FakeAccountExportApi(requestHandler = { _, _ -> requestGate.await() })
        val (store, scope) = store()
        try {
            val controller = AccountExportController(store, repository)
            controller.load()
            controller.request("json")
            assertEquals(1, repository.requestCalls.size)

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
        return SessionStore(
            mutableState = MutableStateFlow(state),
            scope = scope,
            productRepository = repository,
            preferences = AppPreferences(PreferencesContext()),
        ) to scope
    }

    private fun exportRequest(
        id: String = "10000000-0000-4000-8000-000000000001",
        status: String = "sent",
        nextAllowedAt: String,
    ) = AccountExportRequest(
        id = id,
        format = "csv",
        status = status,
        requestedAt = "2026-10-22T10:00:00Z",
        nextAllowedAt = nextAllowedAt,
        completedAt = if (status == "sent") "2026-10-22T10:00:02Z" else null,
        failureCode = null,
    )

    private class FakeAccountExportApi(
        status: AccountExportRequest? = null,
        statusResponses: ArrayDeque<AccountExportRequest?>? = null,
        private val statusFailures: Set<Int> = emptySet(),
        private val requestFailure: Throwable? = null,
        private val requestResponse: suspend (String, String) -> AccountExportStatusResponse = { _, _ ->
            AccountExportStatusResponse(status)
        },
        private val requestHandler: (suspend (String, String) -> AccountExportStatusResponse)? = null,
        private val getHandler: (suspend (Int) -> AccountExportStatusResponse)? = null,
    ) : AccountExportApi {
        private val responses = statusResponses ?: ArrayDeque(listOf(status))
        var getCount = 0
            private set
        val requestCalls = mutableListOf<Pair<String, String>>()

        override suspend fun getAccountExportStatus(): AccountExportStatusResponse {
            getCount += 1
            if (getCount in statusFailures) throw IllegalStateException("synthetic status failure")
            getHandler?.let { return it(getCount) }
            return AccountExportStatusResponse(responses.removeFirstOrNull())
        }

        override suspend fun requestAccountExport(
            format: String,
            mutationId: String,
        ): AccountExportStatusResponse {
            requestCalls += format to mutationId
            requestFailure?.let { throw it }
            return requestHandler?.invoke(format, mutationId) ?: requestResponse(format, mutationId)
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
            private var shouldClear = false
            override fun clear(): SharedPreferences.Editor = apply { shouldClear = true }
            override fun remove(key: String): SharedPreferences.Editor = apply { changes[key] = null }
            override fun putBoolean(key: String, value: Boolean): SharedPreferences.Editor = put(key, value)
            override fun putFloat(key: String, value: Float): SharedPreferences.Editor = put(key, value)
            override fun putInt(key: String, value: Int): SharedPreferences.Editor = put(key, value)
            override fun putLong(key: String, value: Long): SharedPreferences.Editor = put(key, value)
            override fun putString(key: String, value: String?): SharedPreferences.Editor = put(key, value)
            override fun putStringSet(key: String, values: MutableSet<String>?): SharedPreferences.Editor =
                put(key, values?.toSet())
            override fun apply() {
                if (shouldClear) values.clear()
                changes.forEach { (key, value) ->
                    if (value == null) values.remove(key) else values[key] = value
                }
            }
            override fun commit(): Boolean {
                apply()
                return true
            }
            private fun put(key: String, value: Any?): SharedPreferences.Editor = apply {
                changes[key] = value
            }
        }
    }
}
