package com.bookclub.app.feature.reactions.state

import com.bookclub.app.core.auth.pendingmutations.AndroidPendingMutationJournal
import com.bookclub.app.core.auth.pendingmutations.PendingMutationAccountScope
import com.bookclub.app.core.auth.pendingmutations.PendingMutationIntentDescriptor
import com.bookclub.app.core.auth.pendingmutations.PendingMutationJournalDataStore
import com.bookclub.app.core.auth.pendingmutations.PendingMutationPhase
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.product.ProductRepositoryTestBase
import com.bookclub.app.core.product.reactions.PageReactionContentInput
import com.bookclub.app.core.product.reactions.PageReactionCreateRequest
import com.bookclub.app.core.product.reactions.PageReactionMutationRequest
import com.bookclub.app.core.product.reactions.PageReactionTarget
import com.bookclub.app.core.product.reactions.PageReactionVisibility
import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.feature.clubs.services.ClubService
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.library.store.LibraryStore
import com.bookclub.app.feature.library.store.bindPendingMutationAccount
import com.bookclub.app.feature.reactions.models.APIPageReaction
import com.bookclub.app.feature.userbook.models.APIBook
import com.bookclub.app.feature.userbook.models.APIUserBook
import com.bookclub.app.feature.userbook.services.UserBookService
import com.bookclub.app.ui.theme.AccessibilityAnnouncing
import com.bookclub.app.ui.theme.BookclubToastCenter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import mockwebserver3.MockResponse
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/** Account-isolation coverage at the real ReactionsModel -> LibraryStore -> HTTP owner boundary. */
class ReactionsModelAccountIsolationTests : ProductRepositoryTestBase() {
    @Test
    fun acceptedCreateFromPriorAccountCannotPublishIntoTheNewRoute() = runBlocking {
        server.enqueue(
            MockResponse.Builder()
                .code(201)
                .headersDelay(1, TimeUnit.SECONDS)
                .body(reactionJson("old-account-reaction"))
                .build(),
        )
        val context = makeContext()
        val announcements = mutableListOf<String>()
        val toastCenter = toastCenter(context.scope, announcements)
        val dismissCount = AtomicInteger()
        val oldModel = model(context, toastCenter, dismissCount)

        try {
            val mutation = context.scope.async { oldModel.savePageReaction(createRequest()) }
            assertEquals("POST", nextRequest().method)

            context.libraryStore.bindPendingMutationAccount(SECOND_ACCOUNT_ID)
            val newModel = model(context, toastCenter, dismissCount)
            withTimeout(5_000) { mutation.await() }

            assertTrue(context.libraryStore.books.isEmpty())
            assertTrue(oldModel.pageReactions.isEmpty())
            assertTrue(newModel.pageReactions.isEmpty())
            assertNull(oldModel.pageReactionMutationError)
            assertNull(oldModel.ownerError)
            assertTrue(context.journal.allIntents(SECOND_ACCOUNT_ID).isEmpty())
            assertNull(toastCenter.message)
            assertTrue(announcements.isEmpty())
            assertEquals(0, dismissCount.get())
            assertEquals(1, server.requestCount)
        } finally {
            context.scope.cancel()
        }
    }

    @Test
    fun failedCreateFromPriorAccountCannotSetErrorsOrToastForTheNewRoute() = runBlocking {
        server.enqueue(
            MockResponse.Builder()
                .code(503)
                .headersDelay(1, TimeUnit.SECONDS)
                .body("""{"code":"SERVICE_UNAVAILABLE","message":"temporary"}""")
                .build(),
        )
        val context = makeContext()
        val announcements = mutableListOf<String>()
        val toastCenter = toastCenter(context.scope, announcements)
        val dismissCount = AtomicInteger()
        val oldModel = model(context, toastCenter, dismissCount)

        try {
            val mutation = context.scope.async { oldModel.savePageReaction(createRequest()) }
            assertEquals("POST", nextRequest().method)

            context.libraryStore.bindPendingMutationAccount(SECOND_ACCOUNT_ID)
            val newModel = model(context, toastCenter, dismissCount)
            withTimeout(5_000) { mutation.await() }

            assertNull(oldModel.pageReactionMutationError)
            assertNull(oldModel.ownerError)
            assertTrue(oldModel.mutationErrors.isEmpty())
            assertNull(newModel.pageReactionMutationError)
            assertNull(toastCenter.message)
            assertTrue(announcements.isEmpty())
            assertEquals(0, dismissCount.get())
            assertTrue(context.journal.allIntents(SECOND_ACCOUNT_ID).isEmpty())
            assertEquals(1, server.requestCount)
        } finally {
            context.scope.cancel()
        }
    }

    @Test
    fun failedDeleteFromPriorAccountCannotSetErrorsOrToastForTheNewRoute() = runBlocking {
        server.enqueue(
            MockResponse.Builder()
                .code(503)
                .headersDelay(1, TimeUnit.SECONDS)
                .body("""{"code":"SERVICE_UNAVAILABLE","message":"temporary"}""")
                .build(),
        )
        val context = makeContext()
        val announcements = mutableListOf<String>()
        val toastCenter = toastCenter(context.scope, announcements)
        val dismissCount = AtomicInteger()
        val oldModel = model(context, toastCenter, dismissCount).apply {
            pageReactions = listOf(reaction("shared-reaction"))
        }

        try {
            val mutation = context.scope.async { oldModel.deletePageReaction(deleteRequest()) }
            assertEquals("DELETE", nextRequest().method)

            context.libraryStore.bindPendingMutationAccount(SECOND_ACCOUNT_ID)
            val newModel = model(context, toastCenter, dismissCount).apply {
                pageReactions = listOf(reaction("shared-reaction"))
            }
            withTimeout(5_000) { mutation.await() }

            assertNull(oldModel.pageReactionMutationError)
            assertNull(oldModel.ownerError)
            assertTrue(oldModel.mutationErrors.isEmpty())
            assertNull(newModel.pageReactionMutationError)
            assertEquals(listOf("shared-reaction"), newModel.pageReactions.map { it.reactionId })
            assertNull(toastCenter.message)
            assertTrue(announcements.isEmpty())
            assertEquals(0, dismissCount.get())
            assertTrue(context.journal.allIntents(SECOND_ACCOUNT_ID).isEmpty())
            assertEquals(1, server.requestCount)
        } finally {
            context.scope.cancel()
        }
    }

    @Test
    fun oldDeleteCannotCompleteTheNewAccountsSameReactionMutation() = runBlocking {
        server.enqueue(MockResponse.Builder().code(204).headersDelay(1, TimeUnit.SECONDS).build())
        server.enqueue(MockResponse.Builder().code(204).headersDelay(4, TimeUnit.SECONDS).build())
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .body("""{"page":1,"limit":100,"hasNextPage":false,"items":[]}""")
                .build(),
        )
        val context = makeContext()
        val announcements = mutableListOf<String>()
        val toastCenter = toastCenter(context.scope, announcements)
        val dismissCount = AtomicInteger()
        val oldModel = model(context, toastCenter, dismissCount).apply {
            pageReactions = listOf(reaction("shared-reaction"))
        }
        val request = deleteRequest()
        val intent = PendingMutationIntentDescriptor.safe(
            operation = "page-reaction.delete",
            target = USER_BOOK_ID,
            payload = "12:shared-reaction",
        )

        try {
            val oldMutation = context.scope.async { oldModel.deletePageReaction(request) }
            assertEquals("DELETE", nextRequest().method)
            assertEquals(PendingMutationPhase.Pending, context.journal.latest(intent, FIRST_ACCOUNT_ID)?.phase)

            context.libraryStore.bindPendingMutationAccount(SECOND_ACCOUNT_ID)
            val newModel = model(context, toastCenter, dismissCount).apply {
                pageReactions = listOf(reaction("shared-reaction"))
            }
            val newMutation = context.scope.async { newModel.deletePageReaction(request) }
            assertEquals("DELETE", nextRequest().method)
            assertEquals(PendingMutationPhase.Pending, context.journal.latest(intent, SECOND_ACCOUNT_ID)?.phase)

            withTimeout(5_000) { oldMutation.await() }
            assertEquals(PendingMutationPhase.Pending, context.journal.latest(intent, SECOND_ACCOUNT_ID)?.phase)
            assertEquals(listOf("shared-reaction"), newModel.pageReactions.map { it.reactionId })
            assertTrue(announcements.isEmpty())
            assertEquals(0, dismissCount.get())

            withTimeout(7_000) { newMutation.await() }
            assertEquals(PendingMutationPhase.Completed, context.journal.latest(intent, SECOND_ACCOUNT_ID)?.phase)
            assertTrue(newModel.pageReactions.isEmpty())
            assertEquals(listOf("Deleted"), announcements)
            assertEquals(0, dismissCount.get())
        } finally {
            context.scope.cancel()
        }
    }

    @Test
    fun supersededOwnerFeedLoadCannotOverwriteTheNewerGeneration() = runBlocking {
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .headersDelay(1, TimeUnit.SECONDS)
                .body(ownerReactionsJson("stale-reaction"))
                .build(),
        )
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .body(ownerReactionsJson("fresh-reaction"))
                .build(),
        )
        val context = makeContext()
        val model = model(context, toastCenter(context.scope, mutableListOf()), AtomicInteger())

        try {
            val staleLoad = context.scope.async { model.loadOwnerPageReactions(force = true) }
            assertEquals("GET", nextRequest().method)

            val freshLoad = context.scope.async { model.loadOwnerPageReactions(force = true) }
            assertEquals("GET", nextRequest().method)

            withTimeout(5_000) { freshLoad.await() }
            assertEquals(listOf("fresh-reaction"), model.pageReactions.map { it.reactionId })

            withTimeout(5_000) { staleLoad.await() }
            assertEquals(listOf("fresh-reaction"), model.pageReactions.map { it.reactionId })
            assertTrue(model.ownerPageReactionsLoaded)
            assertFalse(model.isLoadingOwnerPageReactions)
            assertEquals(2, server.requestCount)
        } finally {
            context.scope.cancel()
        }
    }

    private fun makeContext(): TestContext {
        credentials.write(CredentialKey.SessionToken, "session-token")
        val client = ApiClient(server.url("/"), OkHttpClient(), credentials)
        val journal = AndroidPendingMutationJournal(dataStore = MemoryJournalDataStore())
        val accountScope = PendingMutationAccountScope(FIRST_ACCOUNT_ID, journal)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val clubs = ClubService(client)
        val libraryStore = LibraryStore(
            service = UserBookService(client),
            clubService = clubs,
            pendingMutationJournal = journal,
            pendingMutationAccountScope = accountScope,
            scope = scope,
            books = listOf(LibraryBook(userBook(), record = null)),
            accountID = FIRST_ACCOUNT_ID,
        )
        return TestContext(scope, libraryStore, clubs, journal)
    }

    private fun model(
        context: TestContext,
        toastCenter: BookclubToastCenter,
        dismissCount: AtomicInteger,
    ) = ReactionsModel(
        route = com.bookclub.app.core.product.reactions.ReactionsRoute(
            userBookId = USER_BOOK_ID,
            initialScope = com.bookclub.app.core.product.reactions.ReactionsScope.Yours,
        ),
        libraryStore = context.libraryStore,
        service = context.clubService,
        viewerName = null,
        viewerPreset = null,
    ).also {
        it.bind(copy.bookclubCopy(ProductLanguage.EnglishUS), toastCenter) { dismissCount.incrementAndGet() }
    }

    private fun toastCenter(scope: CoroutineScope, announcements: MutableList<String>) =
        BookclubToastCenter(AccessibilityAnnouncing { announcements += it }, scope)

    private fun createRequest() = PageReactionCreateRequest(
        target = PageReactionTarget(userBookId = USER_BOOK_ID),
        bookPage = 12L,
        // Exercise an ordinary valid content payload without depending on host-JVM ICU's
        // emoji property tables; the transport owner still runs its normal validation.
        content = PageReactionContentInput.Text("A reaction"),
        visibility = PageReactionVisibility.Private,
    )

    private fun deleteRequest() = PageReactionMutationRequest(
        target = PageReactionTarget(userBookId = USER_BOOK_ID),
        bookPage = 12L,
        reactionId = "shared-reaction",
    )

    private fun reaction(id: String) = APIPageReaction(
        reactionId = id,
        ownerUserBookId = USER_BOOK_ID,
        bookPage = 12L,
        content = null,
        visibility = PageReactionVisibility.Private,
        createdAt = "2026-10-26T12:00:00Z",
        updatedAt = "2026-10-26T12:00:00Z",
    )

    private fun ownerReactionsJson(id: String) =
        """{"items":[${reactionJson(id)}],"page":1,"limit":100,"hasNextPage":false}"""

    private fun userBook() = APIUserBook(
        id = USER_BOOK_ID,
        annotations = emptyList(),
        book = APIBook(
            id = "catalog-book",
            source = "google_books",
            externalId = "isbn-1",
            title = "Book",
            pageCount = 160,
        ),
    )

    private fun nextRequest() = checkNotNull(server.takeRequest(5, TimeUnit.SECONDS)) {
        "Expected the HTTP owner request to reach MockWebServer"
    }

    private data class TestContext(
        val scope: CoroutineScope,
        val libraryStore: LibraryStore,
        val clubService: ClubService,
        val journal: AndroidPendingMutationJournal,
    )

    private class MemoryJournalDataStore : PendingMutationJournalDataStore {
        private var bytes: ByteArray? = null
        override fun read(): ByteArray? = bytes?.copyOf()
        override fun write(data: ByteArray) { bytes = data.copyOf() }
        override fun delete() { bytes = null }
    }

    private companion object {
        const val USER_BOOK_ID = "user-book-1"
        const val FIRST_ACCOUNT_ID = "account-1"
        const val SECOND_ACCOUNT_ID = "account-2"

        val copy = ProductCopy.forTesting(
            mapOf(
                "reactionsDeleted" to ("Deleted" to "Excluído"),
                "reactionsDeleteFailed" to ("Delete failed" to "Falha ao excluir"),
                "reactionsSaveFailed" to ("Save failed" to "Falha ao salvar"),
                "reactionsSaved" to ("Saved" to "Salvo"),
            ),
        )

        fun reactionJson(id: String) =
            """{"reactionId":"$id","ownerUserBookId":"$USER_BOOK_ID","bookPage":12,"content":{"kind":"emoji","emoji":"📚"},"visibility":"private","clubBookIds":[],"createdAt":"2026-10-26T12:00:00Z","updatedAt":"2026-10-26T12:00:00Z"}"""
    }
}
