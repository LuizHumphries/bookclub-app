package com.bookclub.app.feature.badges.state

import com.bookclub.app.core.auth.pendingmutations.AndroidPendingMutationJournal
import com.bookclub.app.core.auth.pendingmutations.PendingMutationIntentDescriptor
import com.bookclub.app.core.auth.pendingmutations.PendingMutationPhase
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.feature.badges.models.BadgeDefinition
import com.bookclub.app.feature.badges.models.BadgeFamily
import com.bookclub.app.feature.badges.models.BadgeSeenReceipt
import com.bookclub.app.feature.badges.models.BadgesResponse
import com.bookclub.app.core.security.InMemoryCredentialStore
import com.bookclub.app.feature.badges.services.BadgesFetching
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BadgesStoreTests {
    @Test
    fun acknowledgesOnlyVisibleAwardsAndKeepsANewAwardOutOfTheDismissedBatch() = runTest {
        val service = Service()
        service.response = response(badge("first"), badge("already-seen", SeenAt), badge("locked").copy(earnedAt = null))
        val store = BadgesStore(service, accountID = "reader", scope = backgroundScope)
        launch { store.loadIfNeeded() }
        runCurrent()
        assertEquals(listOf("first"), store.awardQueue.map { it.id })
        assertTrue(service.acknowledgements.isEmpty())

        store.awardDidAppear("first")
        store.awardDidAppear("first")
        runCurrent()
        assertEquals(1, service.acknowledgements.size)
        store.dismissAwardPresentation(listOf("first"))
        service.response = response(badge("first", seenAt = SeenAt), badge("second"))
        launch { store.refresh() }
        runCurrent()
        assertFalse(store.isAwardPresented)
        store.advanceAwardQueue()
        assertEquals(listOf("second"), store.awardQueue.map { it.id })
        assertTrue(store.isAwardPresented)
    }

    @Test
    fun aConfirmedReceiptSurvivesAnOlderCollectionResponse() = runTest {
        val service = Service().apply { response = response(badge("first")) }
        val store = BadgesStore(service, accountID = "reader", scope = backgroundScope)
        launch { store.loadIfNeeded() }
        runCurrent()

        val held = CompletableDeferred<BadgesResponse>()
        service.nextRead = { held.await() }
        launch { store.refresh() }
        runCurrent()
        store.awardDidAppear("first")
        runCurrent()
        assertEquals(SeenAt, store.items.single().seenAt)
        held.complete(response(badge("first")))
        runCurrent()
        assertEquals(SeenAt, store.items.single().seenAt)
        assertEquals(1, service.acknowledgements.size)
    }

    @Test
    fun anAmbiguousAcknowledgementReusesItsProtectedMutationIdentityAfterRestart() = runTest {
        val credentials = InMemoryCredentialStore()
        val service = Service().apply {
            response = response(badge("first"))
            acknowledge = { _, _ -> throw ApiCallException(ApiFailure.Transport(IOException("response lost"))) }
        }
        val journal = AndroidPendingMutationJournal(com.bookclub.app.core.auth.pendingmutations.CredentialStorePendingMutationDataStore(credentials))
        val first = BadgesStore(service, journal, "reader", scope = backgroundScope)
        launch { first.loadIfNeeded() }
        runCurrent()
        first.awardDidAppear("first")
        runCurrent()
        val originalID = service.acknowledgements.single().second
        assertEquals(PendingMutationPhase.Retryable,
            journal.latest(PendingMutationIntentDescriptor("badge.markSeen", "first"), "reader")?.phase)

        first.dismissAwardPresentation()
        first.advanceAwardQueue()
        launch { first.refresh() }
        runCurrent()
        assertTrue(first.awardQueue.isEmpty())
        assertFalse(first.isAwardPresented)

        service.acknowledge = { id, _ -> BadgeSeenReceipt(id, SeenAt) }
        val restarted = BadgesStore(service, AndroidPendingMutationJournal(com.bookclub.app.core.auth.pendingmutations.CredentialStorePendingMutationDataStore(credentials)), "reader", scope = backgroundScope)
        launch { restarted.loadIfNeeded() }
        runCurrent()
        assertEquals(listOf(originalID, originalID, originalID), service.acknowledgements.map { it.second })
        assertEquals(SeenAt, restarted.items.single().seenAt)
    }

    @Test
    fun changingAccountsDiscardsThePreviousAccountsCollectionAndHeldReceipt() = runTest {
        for (nextAccount in listOf("second-reader", "first-reader")) {
            val service = Service().apply { response = response(badge("first")) }
            val store = BadgesStore(service, accountID = "first-reader", scope = backgroundScope)
            launch { store.loadIfNeeded() }
            runCurrent()
            val held = CompletableDeferred<BadgeSeenReceipt>()
            service.acknowledge = { _, _ -> held.await() }
            store.awardDidAppear("first")
            runCurrent()
            store.clearForSessionLoss()
            store.bindPendingMutationAccount(nextAccount)
            service.response = response(badge("second"))
            launch { store.loadIfNeeded() }
            runCurrent()
            held.complete(BadgeSeenReceipt("first", SeenAt))
            runCurrent()
            assertEquals(listOf("second"), store.items.map { it.id })
            assertNull(store.items.single().seenAt)
            assertEquals(listOf("second"), store.awardQueue.map { it.id })
        }
    }

    @Test
    fun concurrentRefreshRequestsDrainOneFollowUpAndRetainTheLastGoodProjectionOnFailure() = runTest {
        val service = Service().apply { response = response(badge("first", seenAt = SeenAt)) }
        val held = CompletableDeferred<BadgesResponse>()
        service.nextRead = { held.await() }
        val store = BadgesStore(service, scope = backgroundScope)
        launch { store.loadIfNeeded() }
        runCurrent()
        launch { store.refresh() }
        launch { store.refresh() }
        runCurrent()
        assertEquals(1, service.readCount)
        held.complete(service.response)
        runCurrent()
        assertEquals(2, service.readCount)
        assertEquals(BadgesLoadState.Loaded, store.state)
        service.nextRead = { throw IOException("offline") }
        launch { store.refresh() }
        runCurrent()
        assertEquals(BadgesLoadState.Failed, store.state)
        assertEquals(listOf("first"), store.items.map { it.id })
        assertFalse(store.isRefreshing)
    }

    private class Service : BadgesFetching {
        var response = response()
        var nextRead: (suspend () -> BadgesResponse)? = null
        var readCount = 0
        val acknowledgements = mutableListOf<Pair<String, String>>()
        var acknowledge: suspend (String, String) -> BadgeSeenReceipt = { id, _ -> BadgeSeenReceipt(id, SeenAt) }
        override suspend fun getBadges(): BadgesResponse {
            readCount++
            val read = nextRead
            nextRead = null
            return read?.invoke() ?: response
        }
        override suspend fun markBadgeSeen(id: String, clientMutationID: String): BadgeSeenReceipt {
            acknowledgements += id to clientMutationID
            return acknowledge(id, clientMutationID)
        }
    }

    companion object {
        private const val SeenAt = "2026-10-26T15:00:00Z"
        private fun badge(id: String, seenAt: String? = null) = BadgeDefinition(
            id, BadgeFamily.FirstEvents, "First book", "Finished a book", null, "2026-10-25T12:00:00Z", seenAt,
        )
        private fun response(vararg items: BadgeDefinition) = BadgesResponse(items.toList(), emptyList())
    }
}
