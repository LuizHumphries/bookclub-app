package com.bookclub.app.app

import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.core.security.InMemoryCredentialStore
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

class MutationIntentStoreTest {
    private var nextId = 0
    private val store = MutationIntentStore(idProvider = { "mutation-${++nextId}" })

    @Test
    fun responseLessRetryReusesTheSameMutationId() {
        val first = store.idFor("close:club-1")

        store.fail(
            "close:club-1",
            ApiCallException(ApiFailure.Transport(IOException("response lost"))),
        )

        assertEquals(first, store.idFor("close:club-1"))
    }

    @Test
    fun deterministicFailureStartsANewAttempt() {
        val first = store.idFor("close:club-1")

        store.fail(
            "close:club-1",
            ApiCallException(ApiFailure.UnexpectedStatus(409, null, "conflict")),
        )

        assertNotEquals(first, store.idFor("close:club-1"))
    }

    @Test
    fun successAndDismissalDiscardTheRetryContext() {
        store.idFor("leave:club-1")
        store.complete("leave:club-1")
        assertNull(store.pendingId("leave:club-1"))

        store.idFor("leave:club-2")
        store.abandon("leave:club-2")
        assertNull(store.pendingId("leave:club-2"))
    }

    @Test
    fun persistsExactSafeIntentFieldsInProtectedJournal() {
        val credentials = InMemoryCredentialStore()
        val intent = MutationIntent.safe("user-book.update", "user-book-123", "rating=4.5")
        val first = MutationIntentStore(
            idProvider = { "persistent-id" },
            credentialStore = credentials,
            nowEpochMillis = { 1_000L },
        )
        first.setAccount("account-a")

        assertEquals("persistent-id", first.idFor(intent))
        val stored = requireNotNull(credentials.read(CredentialKey.PendingMutationJournal))
        assertTrue(stored.contains("user-book.update"))
        assertTrue(stored.contains("user-book-123"))
        assertTrue(stored.contains("rating=4.5"))
        assertTrue(stored.contains("persistent-id"))

        first.fail(
            intent,
            ApiCallException(ApiFailure.Transport(IOException("response lost"))),
        )
        val recovery = first.recoverableIntents().single()
        assertEquals("rating=4.5", recovery.payload)
        assertEquals(MutationPhase.Retryable, recovery.phase)
        assertEquals(1_000L, recovery.createdAtEpochMillis)

        val restarted = MutationIntentStore(
            idProvider = { "new-id" },
            credentialStore = credentials,
            nowEpochMillis = { 1_000L },
        )
        restarted.setAccount("account-a")
        assertEquals("persistent-id", restarted.idFor(intent))
        restarted.complete(intent)
        assertTrue(restarted.recoverableIntents().isEmpty())
        assertTrue(requireNotNull(credentials.read(CredentialKey.PendingMutationJournal)).contains("Completed"))

        restarted.setAccount("account-b")
        assertEquals("new-id", restarted.idFor(intent))
    }

    @Test
    fun sensitiveInvitationIntentIsMemoryOnlyAcrossRestart() {
        val credentials = InMemoryCredentialStore()
        val intent = invitationAcceptIntent("invite-secret-must-not-be-persisted")
        val first = MutationIntentStore(
            idProvider = { "persistent-id" },
            credentialStore = credentials,
        )
        first.setAccount("account-a")
        assertEquals("persistent-id", first.idFor(intent))
        assertNull(credentials.read(CredentialKey.PendingMutationJournal))

        val restarted = MutationIntentStore(
            idProvider = { "new-id" },
            credentialStore = credentials,
        )
        restarted.setAccount("account-a")
        assertEquals("new-id", restarted.idFor(intent))
    }

    @Test
    fun discardsLegacyHashOnlyJournalInsteadOfClaimingRecovery() {
        val credentials = InMemoryCredentialStore()
        credentials.write(
            CredentialKey.PendingMutationJournal,
            """{"version":2,"entries":[{"accountId":"account-a","operation":"user-book.add","target":"external-book","payloadDigest":"legacy-digest","mutationId":"legacy-id","createdAtEpochMillis":1000,"phase":"Retryable"}]}""",
        )
        val intent = userBookAddIntent("google-book-123")
        val store = MutationIntentStore(
            idProvider = { "new-id" },
            credentialStore = credentials,
            nowEpochMillis = { 1_000L },
        )
        store.setAccount("account-a")

        assertTrue(store.recoverableIntents().isEmpty())
        assertEquals("new-id", store.idFor(intent))
    }

    @Test
    fun correctionReplacementFailureRemainsRecoverableAfterCompletedDeletionAndRestart() {
        val credentials = InMemoryCredentialStore()
        val deleteIntent = readingCorrectionDeleteIntent("book-1", "record-old")
        val replacementIntent = readingCorrectionCreateIntent("book-1", "record-old")
        val first = MutationIntentStore(
            idProvider = { "mutation-${++nextId}" },
            credentialStore = credentials,
            nowEpochMillis = { 1_000L },
        )
        first.setAccount("account-a")

        val deleteID = first.idFor(deleteIntent)
        val replacementID = first.idFor(replacementIntent)
        first.complete(deleteIntent)
        // A correction replacement is explicitly retried even when its response was
        // deterministic; the completed DELETE must remain the phase boundary.
        val deterministicFailure = ApiCallException(
            ApiFailure.UnexpectedStatus(409, null, "replacement rejected"),
        )
        assertFalse(first.hasAmbiguousOutcome(deterministicFailure))
        first.retainForExplicitRetry(replacementIntent)

        val restarted = MutationIntentStore(
            idProvider = { "new-id" },
            credentialStore = credentials,
            nowEpochMillis = { 1_000L },
        )
        restarted.setAccount("account-a")

        val recovery = restarted.recoverableIntents()
            .single { it.operation == "reading.correction.create" }
        assertEquals("record-old", recovery.payload)
        assertEquals(replacementID, restarted.idFor(replacementIntent))
        assertEquals(MutationPhase.Completed, restarted.latest(deleteIntent)?.phase)
        assertEquals(deleteID, restarted.latest(deleteIntent)?.mutationId)
    }

    @Test
    fun correctionRecoveryRetriesAmbiguousDeletionWithTheSameDeletionIDBeforeCreate() {
        val credentials = InMemoryCredentialStore()
        val deleteIntent = readingCorrectionDeleteIntent("book-1", "record-old")
        val replacementIntent = readingCorrectionCreateIntent("book-1", "record-old")
        val first = MutationIntentStore(
            idProvider = { "mutation-${++nextId}" },
            credentialStore = credentials,
            nowEpochMillis = { 1_000L },
        )
        first.setAccount("account-a")

        val deleteID = first.idFor(deleteIntent)
        first.idFor(replacementIntent)
        first.fail(
            deleteIntent,
            ApiCallException(ApiFailure.Transport(IOException("response lost"))),
        )

        val restarted = MutationIntentStore(
            idProvider = { "new-id" },
            credentialStore = credentials,
            nowEpochMillis = { 1_000L },
        )
        restarted.setAccount("account-a")

        assertTrue(restarted.recoverableIntents().any {
            it.operation == "reading.correction.create" && it.payload == "record-old"
        })
        assertEquals(MutationPhase.Retryable, restarted.latest(deleteIntent)?.phase)
        assertEquals(deleteID, restarted.idFor(deleteIntent))
        restarted.complete(deleteIntent)
        assertEquals(MutationPhase.Completed, restarted.latest(deleteIntent)?.phase)
    }

    @Test
    fun expiredSafeIntentRequiresExplicitReconciliation() {
        val credentials = InMemoryCredentialStore()
        var now = 1_000L
        var nextID = 0
        val intent = MutationIntent.safe("user-book.update", "user-book-123", "rating=4.5")
        val store = MutationIntentStore(
            idProvider = { if (nextID++ == 0) "old-id" else "new-id" },
            credentialStore = credentials,
            nowEpochMillis = { now },
        )
        store.setAccount("account-a")
        assertEquals("old-id", store.idFor(intent))
        now += 3 * 24 * 60 * 60 * 1000L + 1

        assertTrue(store.isExpired(intent))
        assertThrows(MutationIntentExpiredException::class.java) { store.idFor(intent) }
        assertEquals(MutationPhase.Expired, store.expiredIntents().single().phase)

        assertEquals("new-id", store.reconcileExpired(intent))
        assertEquals("new-id", store.idFor(intent))
    }

    @Test
    fun boundsTheProtectedJournal() {
        val credentials = InMemoryCredentialStore()
        val store = MutationIntentStore(credentialStore = credentials)
        store.setAccount("account-a")

        repeat(65) { index -> store.idFor(userBookAddIntent("external-$index")) }

        val restarted = MutationIntentStore(credentialStore = credentials)
        restarted.setAccount("account-a")
        val recoverable = restarted.recoverableIntents()
        assertEquals(64, recoverable.size)
        assertFalse(recoverable.any { it.payload == "external-0" })
        assertTrue(recoverable.any { it.payload == "external-64" })
    }
}
