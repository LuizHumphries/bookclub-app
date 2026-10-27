package com.bookclub.app.core.auth.pendingmutations

import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.core.security.InMemoryCredentialStore
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class AndroidPendingMutationJournalTest {
    @Test
    fun journalKeepsSafeRecordsAccountScopedAndNeverPersistsSensitiveDescriptors() {
        val credentials = InMemoryCredentialStore()
        val journal = AndroidPendingMutationJournal(
            dataStore = CredentialStorePendingMutationDataStore(credentials),
            nowEpochMillis = { 1_000L },
        )
        val safe = PendingMutationIntentDescriptor.safe("reading.progress", "record-1", "12")
        val sensitive = PendingMutationIntentDescriptor.sensitive(
            "club.invitation.accept",
            "invitation-1",
            "secret-invitation-code",
        )

        journal.save("safe-id", safe, "account-a", Instant.ofEpochMilli(1_000L))
        journal.save("sensitive-id", sensitive, "account-a", Instant.ofEpochMilli(1_000L))

        assertEquals("safe-id", journal.mutationID(safe, "account-a"))
        assertNull(journal.mutationID(safe, "account-b"))
        assertEquals(listOf("safe-id"), journal.recoverableIntents("account-a").map { it.mutationID })
        assertTrue(journal.allIntents("account-b").isEmpty())
        val persisted = requireNotNull(credentials.read(CredentialKey.PendingMutationJournal))
        assertTrue(persisted.contains("reading.progress"))
        assertTrue(persisted.contains("record-1"))
        assertTrue(persisted.contains("12"))
        assertFalse(persisted.contains("secret-invitation-code"))
        assertFalse(persisted.contains("sensitive-id"))
    }

    @Test
    fun scopeClearsOnlyPreviousAccountAndAdvancesEpochOnlyWhenIdentityChanges() {
        val journal = AndroidPendingMutationJournal(nowEpochMillis = { 1_000L })
        val accountA = PendingMutationIntentDescriptor.safe("user-book.rating", "book-a", "4")
        val accountB = PendingMutationIntentDescriptor.safe("user-book.rating", "book-b", "5")
        journal.save("a-id", accountA, "account-a", Instant.ofEpochMilli(1_000L))
        journal.save("b-id", accountB, "account-b", Instant.ofEpochMilli(1_000L))
        val scope = PendingMutationAccountScope("account-a", journal)

        scope.bind("account-b")
        val switchedEpoch = scope.epoch
        scope.bind(" account-b ")

        assertEquals("account-b", scope.accountID)
        assertEquals(1L, switchedEpoch)
        assertEquals(switchedEpoch, scope.epoch)
        assertTrue(journal.allIntents("account-a").isEmpty())
        assertEquals("b-id", journal.mutationID(accountB, "account-b"))
    }

    @Test
    fun expiredIntentRequiresExplicitReconciliationBeforeAnIdCanBeReused() {
        var now = 1_000L
        val journal = AndroidPendingMutationJournal(nowEpochMillis = { now })
        val intent = PendingMutationIntentDescriptor.safe("reading.progress", "record-1", "30")
        journal.save("old-id", intent, "account-a", Instant.ofEpochMilli(now))
        now += 3 * 24 * 60 * 60 * 1000L + 1

        assertTrue(journal.isExpired(intent, "account-a"))
        assertNull(journal.mutationID(intent, "account-a"))
        assertEquals(PendingMutationPhase.Expired, journal.expiredIntents("account-a").single().phase)
        assertEquals(PendingMutationPhase.Pending, journal.allIntents("account-a").single().phase)

        journal.reconcileExpired(intent, "account-a", "new-id", Instant.ofEpochMilli(now))

        assertFalse(journal.isExpired(intent, "account-a"))
        assertEquals("new-id", journal.mutationID(intent, "account-a"))
        val history = journal.allIntents("account-a")
        assertEquals(PendingMutationPhase.Expired, history.single { it.mutationID == "old-id" }.phase)
        assertEquals(PendingMutationPhase.Pending, history.single { it.mutationID == "new-id" }.phase)
    }

    @Test
    fun canonicalBadgeAcknowledgementRecoversAnOlderPersistedOperationName() {
        val credentials = InMemoryCredentialStore().also {
            it.write(
                CredentialKey.PendingMutationJournal,
                """{"version":3,"entries":[{"accountId":"account-a","operation":"badge.seen","target":"badge-1","mutationId":"pending-id","createdAtEpochMillis":1000,"phase":"Retryable"}]}""",
            )
        }
        val journal = AndroidPendingMutationJournal(
            dataStore = CredentialStorePendingMutationDataStore(credentials),
            nowEpochMillis = { 1_000L },
        )
        val canonicalIntent = PendingMutationIntentDescriptor.safe("badge.markSeen", "badge-1")

        assertEquals("pending-id", journal.mutationID(canonicalIntent, "account-a"))
        assertEquals("badge.markSeen", journal.latest(canonicalIntent, "account-a")?.operation)
    }

    @Test
    fun versionlessAndroidV3JournalRestoresAndRewritesThroughCredentialStore() {
        val credentials = InMemoryCredentialStore().also {
            // The previous Android writer had version = 3 as a default, so its Json
            // configuration omitted this field when it encoded the document.
            it.write(
                CredentialKey.PendingMutationJournal,
                """{"entries":[{"accountId":"account-a","operation":"reading.progress","target":"record-1","payload":"42","mutationId":"legacy-retry","createdAtEpochMillis":1000,"phase":"Retryable"}]}""",
            )
        }
        val dataStore = CredentialStorePendingMutationDataStore(credentials)
        val intent = PendingMutationIntentDescriptor.safe("reading.progress", "record-1", "42")
        val restored = AndroidPendingMutationJournal(dataStore = dataStore, nowEpochMillis = { 1_000L })

        assertEquals("legacy-retry", restored.mutationID(intent, "account-a"))
        assertEquals(PendingMutationPhase.Retryable, restored.latest(intent, "account-a")?.phase)

        restored.mark("legacy-retry", intent, "account-a", PendingMutationPhase.Completed)
        val rewritten = requireNotNull(credentials.read(CredentialKey.PendingMutationJournal))
        assertEquals(3, Json.parseToJsonElement(rewritten).jsonObject.getValue("version").jsonPrimitive.int)
        val restarted = AndroidPendingMutationJournal(dataStore = dataStore, nowEpochMillis = { 1_000L })

        assertNull(restarted.mutationID(intent, "account-a"))
        assertEquals(PendingMutationPhase.Completed, restarted.latest(intent, "account-a")?.phase)
    }

    @Test
    fun explicitIncompatibleJournalVersionIsStillDeleted() {
        val credentials = InMemoryCredentialStore().also {
            it.write(
                CredentialKey.PendingMutationJournal,
                """{"version":2,"entries":[{"accountId":"account-a","operation":"reading.progress","target":"record-1","payload":"42","mutationId":"v2-retry","createdAtEpochMillis":1000,"phase":"Retryable"}]}""",
            )
        }
        val journal = AndroidPendingMutationJournal(
            dataStore = CredentialStorePendingMutationDataStore(credentials),
            nowEpochMillis = { 1_000L },
        )
        val intent = PendingMutationIntentDescriptor.safe("reading.progress", "record-1", "42")

        assertNull(journal.mutationID(intent, "account-a"))
        assertTrue(journal.allIntents("account-a").isEmpty())
        assertNull(credentials.read(CredentialKey.PendingMutationJournal))
    }

    @Test
    fun ambiguousRetryReusesTheMutationIDButARejectedAttemptGetsANewID() {
        val journal = AndroidPendingMutationJournal(nowEpochMillis = { 1_000L })
        val intent = PendingMutationIntentDescriptor.safe("club.close", "club-1")
        journal.save("ambiguous-id", intent, "account-a", Instant.ofEpochMilli(1_000L))
        journal.mark("ambiguous-id", intent, "account-a", PendingMutationPhase.Retryable)

        assertEquals("ambiguous-id", journal.mutationID(intent, "account-a"))

        journal.mark("ambiguous-id", intent, "account-a", PendingMutationPhase.Abandoned)
        assertNull(journal.mutationID(intent, "account-a"))
        journal.save("new-attempt-id", intent, "account-a", Instant.ofEpochMilli(1_001L))
        assertEquals("new-attempt-id", journal.mutationID(intent, "account-a"))
        journal.mark("new-attempt-id", intent, "account-a", PendingMutationPhase.Completed)
        assertNull(journal.mutationID(intent, "account-a"))
    }

    @Test
    fun safeRetrySurvivesRestartWhileSensitiveIntentDoesNotReachProtectedStorage() {
        val credentials = InMemoryCredentialStore()
        val dataStore = CredentialStorePendingMutationDataStore(credentials)
        val safe = PendingMutationIntentDescriptor.safe("user-book.rating", "book-1", "4")
        val sensitive = PendingMutationIntentDescriptor.sensitive("user-book.review.create", "book-1", "private prose")
        val first = AndroidPendingMutationJournal(dataStore, nowEpochMillis = { 1_000L })
        first.save("rating-id", safe, "account-a", Instant.ofEpochMilli(1_000L))
        first.mark("rating-id", safe, "account-a", PendingMutationPhase.Retryable)
        first.save("review-id", sensitive, "account-a", Instant.ofEpochMilli(1_000L))

        val restarted = AndroidPendingMutationJournal(dataStore, nowEpochMillis = { 1_000L })

        assertEquals("rating-id", restarted.mutationID(safe, "account-a"))
        assertNull(restarted.mutationID(sensitive, "account-a"))
        val recovered = restarted.recoverableIntents("account-a").single()
        assertEquals(safe.operation, recovered.operation)
        assertEquals(safe.target, recovered.target)
        assertEquals(safe.payload, recovered.payload)
        assertEquals(Instant.ofEpochMilli(1_000L), recovered.createdAt)
        assertEquals(PendingMutationPhase.Retryable, recovered.phase)
        val persisted = requireNotNull(credentials.read(CredentialKey.PendingMutationJournal))
        assertTrue(persisted.contains("rating-id"))
        assertFalse(persisted.contains("private prose"))
        assertFalse(persisted.contains("review-id"))
    }

    @Test
    fun legacyV3PayloadDigestDoesNotBecomeARecoverableSearchAddPayload() {
        val credentials = InMemoryCredentialStore().also {
            it.write(
                CredentialKey.PendingMutationJournal,
                """{"version":3,"entries":[{"accountId":"account-a","operation":"user-book.add","target":"external-book","payloadDigest":"legacy-digest","mutationId":"legacy-id","createdAtEpochMillis":1000,"phase":"Retryable"}]}""",
            )
        }
        val journal = AndroidPendingMutationJournal(
            dataStore = CredentialStorePendingMutationDataStore(credentials),
            nowEpochMillis = { 1_000L },
        )
        val canonicalAdd = PendingMutationIntentDescriptor.searchAdd("catalog-item", "external-book")

        assertNull(journal.mutationID(canonicalAdd, "account-a"))
    }

    @Test
    fun terminalEntriesAreEvictedBeforeUnresolvedAndCorrectionPhasesStayTogether() {
        val journal = AndroidPendingMutationJournal(maxEntries = 2, nowEpochMillis = { 1_000L })
        val firstTerminal = PendingMutationIntentDescriptor.safe("user-book.rating", "terminal-1", "4")
        val secondTerminal = PendingMutationIntentDescriptor.safe("user-book.rating", "terminal-2", "4")
        val unresolved = PendingMutationIntentDescriptor.safe("user-book.add", "catalog-item", "isbn-1")
        journal.save("terminal-1-id", firstTerminal, "account-a", Instant.ofEpochMilli(1_000L))
        journal.mark("terminal-1-id", firstTerminal, "account-a", PendingMutationPhase.Completed)
        journal.save("terminal-2-id", secondTerminal, "account-a", Instant.ofEpochMilli(1_000L))
        journal.mark("terminal-2-id", secondTerminal, "account-a", PendingMutationPhase.Completed)
        journal.save("unresolved-id", unresolved, "account-a", Instant.ofEpochMilli(1_000L))

        assertEquals(listOf("unresolved-id"), journal.recoverableIntents("account-a").map { it.mutationID })

        val correctionJournal = AndroidPendingMutationJournal(maxEntries = 2, nowEpochMillis = { 1_000L })
        val deletion = PendingMutationIntentDescriptor.safe("reading.correction.delete", "record-old", "book-1")
        val replacement = PendingMutationIntentDescriptor.safe("reading.correction.create", "book-1", "record-old")
        correctionJournal.save("delete-id", deletion, "account-a", Instant.ofEpochMilli(1_000L))
        correctionJournal.mark("delete-id", deletion, "account-a", PendingMutationPhase.Completed)
        correctionJournal.save("replacement-id", replacement, "account-a", Instant.ofEpochMilli(1_000L))
        repeat(3) { index ->
            val terminal = PendingMutationIntentDescriptor.safe("user-book.rating", "terminal-$index", "5")
            val mutationID = "extra-terminal-$index"
            correctionJournal.save(mutationID, terminal, "account-a", Instant.ofEpochMilli(1_000L))
            correctionJournal.mark(mutationID, terminal, "account-a", PendingMutationPhase.Completed)
        }

        assertEquals(PendingMutationPhase.Completed, correctionJournal.latest(deletion, "account-a")?.phase)
        assertEquals(PendingMutationPhase.Pending, correctionJournal.latest(replacement, "account-a")?.phase)
    }

    @Test
    fun unresolvedSafeEntriesRemainAvailableWhenTheSoftJournalBoundIsExceeded() {
        val journal = AndroidPendingMutationJournal(maxEntries = 2, nowEpochMillis = { 1_000L })
        val intents = (0 until 4).map { index ->
            PendingMutationIntentDescriptor.safe("user-book.rating", "book-$index", index.toString())
        }

        intents.forEachIndexed { index, intent ->
            journal.save("mutation-$index", intent, "account-a", Instant.ofEpochMilli(1_000L))
        }

        val recovered = journal.recoverableIntents("account-a")
        assertEquals(4, recovered.size)
        assertEquals(listOf("0", "1", "2", "3"), recovered.map { it.payload })
    }

    @Test
    fun completedCorrectionDeletesStayWithUnresolvedCreateAndStartAcrossTrimAndRestart() {
        val credentials = InMemoryCredentialStore()
        val dataStore = CredentialStorePendingMutationDataStore(credentials)
        val journal = AndroidPendingMutationJournal(
            dataStore = dataStore,
            nowEpochMillis = { 1_000L },
            maxEntries = 64,
        )
        val corrections = listOf(
            Triple("reading.correction.start", "book-start", "record-start"),
            Triple("reading.correction.create", "book-create", "record-create"),
        )

        corrections.forEach { (operation, bookID, oldRecordID) ->
            val deletion = PendingMutationIntentDescriptor.safe(
                "reading.correction.delete",
                oldRecordID,
                bookID,
            )
            val replacement = PendingMutationIntentDescriptor.safe(operation, bookID, oldRecordID)
            journal.save("delete-$bookID", deletion, "account-a", Instant.ofEpochMilli(1_000L))
            journal.mark("delete-$bookID", deletion, "account-a", PendingMutationPhase.Completed)
            journal.save("replacement-$bookID", replacement, "account-a", Instant.ofEpochMilli(1_000L))
        }
        repeat(70) { index ->
            val terminal = PendingMutationIntentDescriptor.safe("user-book.rating", "book-$index", "5")
            val mutationID = "terminal-$index"
            journal.save(mutationID, terminal, "account-a", Instant.ofEpochMilli(1_000L))
            journal.mark(mutationID, terminal, "account-a", PendingMutationPhase.Completed)
        }

        val restarted = AndroidPendingMutationJournal(
            dataStore = dataStore,
            nowEpochMillis = { 1_000L },
            maxEntries = 64,
        )

        assertEquals(64, restarted.allIntents("account-a").size)
        corrections.forEach { (operation, bookID, oldRecordID) ->
            val deletion = PendingMutationIntentDescriptor.safe(
                "reading.correction.delete",
                oldRecordID,
                bookID,
            )
            val replacement = PendingMutationIntentDescriptor.safe(operation, bookID, oldRecordID)
            assertEquals(PendingMutationPhase.Completed, restarted.latest(deletion, "account-a")?.phase)
            assertEquals("replacement-$bookID", restarted.mutationID(replacement, "account-a"))
        }
    }
}
