package com.bookclub.app.feature.account

import com.bookclub.app.core.auth.AuthRepository
import com.bookclub.app.core.auth.AuthService
import com.bookclub.app.core.auth.AuthSessionSnapshot
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.core.security.InMemoryCredentialStore
import java.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/** Account owns export reconciliation and profile lifecycle; transport stays real at the auth boundary. */
class AccountTabViewModelTests {
    private val server = MockWebServer()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private val credentials = InMemoryCredentialStore()
    private var session: AuthSessionSnapshot? = AuthSessionSnapshot(AuthUser(id = "reader", name = "Original", email = "reader@example.test", emailVerified = true), 1L)
    private lateinit var auth: AuthService
    private val events = mutableListOf<String>()
    private val copy = ProductCopy.forTesting(listOf("accountExportStatusUnavailable", "accountExportRequestFailed", "enterName", "profileUpdateFailed", "authRequestFailed", "enterPassword", "deleteWrongPassword", "deleteOwnsClub", "verifyEmailSent", "changePasswordSent").associateWith { it to it })

    @Before fun setup() {
        server.start()
        credentials.write(CredentialKey.SessionToken, "fixture-token")
        val client = ApiClient(server.url("/"), OkHttpClient(), credentials)
        auth = AuthService(AuthRepository(client, credentials), { session },
            onUserUpdated = { user -> session = session?.copy(user = user) },
            onSignedOut = { events += "signedOut"; session = null },
            onAccountDeleted = { id -> events += "deleted:$id" })
    }
    @After fun teardown() { scope.cancel(); server.close() }

    @Test fun serverCooldownAndUnknownStatusFailClosedUntilAuthoritativeRead(): Unit = runBlocking {
        val service = ExportFixture(ArrayDeque(listOf(request(status = "future_status"), request(status = "failed"), request(nextAllowedAt = Instant.now().plusSeconds(86_400).toString()))))
        val model = model(service)
        model.loadAccountExportStatus()
        model.requestAccountExport("csv")
        assertTrue(model.needsAccountExportStatusRefresh)
        assertTrue(service.posts.isEmpty())
        model.loadAccountExportStatus()
        assertFalse(model.needsAccountExportStatusRefresh)
        model.requestAccountExport("json")
        assertEquals("json", service.posts.single().first)
        model.requestAccountExport("csv")
        assertEquals(1, service.posts.size)
        assertEquals("sent", model.accountExportRequest?.status)
    }

    @Test fun ambiguousPostAndFailedReadPermitOnlyStatusRecoveryWithOneMutation(): Unit = runBlocking {
        val cooldown = request(nextAllowedAt = Instant.now().plusSeconds(86_400).toString())
        val service = ExportFixture(ArrayDeque(listOf(null, cooldown)), failReads = setOf(2), failPost = true)
        val model = model(service)
        model.loadAccountExportStatus()
        model.requestAccountExport("json")
        val mutation = service.posts.single().second
        assertTrue(model.needsAccountExportStatusRefresh)
        assertEquals("accountExportRequestFailed", model.accountExportErrorMessage)
        model.requestAccountExport("csv")
        assertEquals(mutation, service.posts.single().second)
        model.loadAccountExportStatus()
        assertEquals(cooldown, model.accountExportRequest)
        assertFalse(model.needsAccountExportStatusRefresh)
        assertNull(model.accountExportErrorMessage)
        assertEquals(1, service.posts.size)
    }

    @Test fun offlineInitialReadAndProcessingStatusRequireManualReadBeforeAnyPost(): Unit = runBlocking {
        val service = ExportFixture(ArrayDeque(listOf(request(status = "processing"), request(status = "delivery_unknown"))), failReads = setOf(1))
        val model = model(service)
        model.loadAccountExportStatus()
        model.requestAccountExport("csv")
        assertTrue(service.posts.isEmpty())
        assertEquals("accountExportStatusUnavailable", model.accountExportErrorMessage)
        model.loadAccountExportStatus()
        assertEquals("processing", model.accountExportRequest?.status)
        model.requestAccountExport("json")
        assertTrue(service.posts.isEmpty())
        model.loadAccountExportStatus()
        assertEquals("delivery_unknown", model.accountExportRequest?.status)
        assertFalse(model.needsAccountExportStatusRefresh)
    }

    @Test fun heldOlderReadCannotOverwriteNewerPostOrReplacementAccount(): Unit = runBlocking {
        val held = CompletableDeferred<AccountExportRequest?>()
        val service = ExportFixture(ArrayDeque(listOf(null)), read = { call -> if (call == 2) withContext(NonCancellable) { held.await() } else null })
        val model = model(service)
        model.loadAccountExportStatus()
        val old = scope.launch { model.loadAccountExportStatus() }
        model.requestAccountExport("csv")
        assertEquals("sent", model.accountExportRequest?.status)
        held.complete(request(status = "processing"))
        old.join()
        assertEquals("sent", model.accountExportRequest?.status)
        val late = CompletableDeferred<AccountExportRequest?>()
        service.post = { _, _ -> withContext(NonCancellable) { late.await() } }
        model.loadAccountExportStatus()
        model.requestAccountExport("json")
        session = AuthSessionSnapshot(AuthUser(id = "other", emailVerified = true), 2L)
        model.clearForSessionLoss()
        late.complete(request())
        assertNull(model.accountExportRequest)
        assertTrue(model.needsAccountExportStatusRefresh)
        assertNull(model.accountExportErrorMessage)
    }

    @Test fun nameAndInitialsUseAcceptedUserAndKeepFailureDraftForRetry(): Unit = runBlocking {
        val model = model()
        model.startNameEdit("  New name  ")
        server.enqueue(MockResponse.Builder().code(200).body("""{"user":{"id":"reader","name":"New name","email":"reader@example.test","avatarPreset":"reader-1"}}""").build())
        assertTrue(model.saveName())
        assertEquals("New name", session?.user?.name)
        assertFalse(model.isEditingName)
        assertEquals("", model.draftName)
        assertEquals("\"New name\"", Json.parseToJsonElement(server.takeRequest().body!!.utf8()).jsonObject["name"].toString())
        server.enqueue(MockResponse.Builder().code(503).body("{}").build())
        assertFalse(model.saveAvatarPreset(null))
        assertEquals("reader-1", session?.user?.avatarPreset)
        assertNotNull(model.profileErrorMessage)
        assertEquals("null", Json.parseToJsonElement(server.takeRequest().body!!.utf8()).jsonObject["avatarPreset"].toString())
        server.enqueue(MockResponse.Builder().code(200).body("""{"user":{"id":"reader","name":"New name","avatarPreset":null}}""").build())
        assertTrue(model.saveAvatarPreset(null))
        assertNull(session?.user?.avatarPreset)
        assertNull(model.profileErrorMessage)
    }

    @Test fun deletionRemovesCapturedAccountRecoveryBeforeSignOutWhileLogoutDoesNot(): Unit = runBlocking {
        val model = model()
        model.startDelete()
        model.deleteAccount()
        assertEquals(0, server.requestCount)
        assertEquals("enterPassword", model.deleteErrorMessage)
        model.deletePassword = "fixture-password"
        server.enqueue(MockResponse.Builder().code(204).build())
        model.deleteAccount()
        assertEquals(listOf("deleted:reader", "signedOut"), events)
        assertEquals("", model.deletePassword)
        assertFalse(model.isConfirmingDelete)
        session = AuthSessionSnapshot(AuthUser(id = "other"), 2L)
        credentials.write(CredentialKey.SessionToken, "next-token")
        server.enqueue(MockResponse.Builder().code(200).build())
        model.signOut()
        assertEquals(listOf("deleted:reader", "signedOut", "signedOut"), events)
    }

    @Test fun signOutWaitsForFenceAndNeverAppliesItToReplacementSession(): Unit = runBlocking {
        val model = model()
        val ready = CompletableDeferred<Boolean>()
        val pending = scope.launch { model.signOut(beforeSignOut = { id, generation ->
            assertEquals("reader", id); assertEquals(1L, generation); ready.await()
        }) }
        assertTrue(model.isSigningOut)
        assertEquals(0, server.requestCount)
        session = AuthSessionSnapshot(AuthUser(id = "other"), 2L)
        ready.complete(true)
        pending.join()
        assertEquals(0, server.requestCount)
        assertFalse(model.isSigningOut)
        assertEquals("other", session?.user?.id)
    }

    private fun model(service: AccountExportServicing? = null) = AccountTabViewModel(auth, service, copy, scope)
    private fun request(status: String = "sent", nextAllowedAt: String = "2000-01-01T00:00:00Z") = AccountExportRequest("request-1", "csv", status, "2026-10-22T10:00:00Z", nextAllowedAt)
    private inner class ExportFixture(
        private val responses: ArrayDeque<AccountExportRequest?>,
        private val failReads: Set<Int> = emptySet(),
        private val failPost: Boolean = false,
        private val read: (suspend (Int) -> AccountExportRequest?)? = null,
    ) : AccountExportServicing {
        var reads = 0
        val posts = mutableListOf<Pair<String, String>>()
        var post: suspend (String, String) -> AccountExportRequest? = { _, _ -> responses.removeFirstOrNull() ?: request() }
        override suspend fun getStatus(): AccountExportRequest? {
            reads++
            if (reads in failReads) throw IllegalStateException("fixture offline")
            return read?.invoke(reads) ?: responses.removeFirstOrNull()
        }
        override suspend fun request(format: String, mutationID: String): AccountExportRequest? {
            posts += format to mutationID
            if (failPost) throw IllegalStateException("fixture lost response")
            return post(format, mutationID)
        }
    }
}
