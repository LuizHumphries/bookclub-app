package com.bookclub.app.core.product

import com.bookclub.app.testsupport.MainDispatcherRule
import org.junit.Rule
import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.feature.library.models.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.core.product.sharedreading.*
import com.bookclub.app.core.product.userbook.*
import com.bookclub.app.core.security.InMemoryCredentialStore
import java.time.*
import kotlinx.serialization.json.*
import mockwebserver3.*
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.*
import org.junit.Before

abstract class ProductRepositoryTestBase {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()
    protected lateinit var server: MockWebServer
    protected lateinit var credentials: InMemoryCredentialStore
    protected lateinit var repository: ProductRepository

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        credentials = InMemoryCredentialStore()
        repository = ProductRepository(
            ApiClient(server.url("/"), OkHttpClient(), credentials),
        )
    }

    @After
    fun tearDown() {
        server.close()
    }

    protected fun pollPage(page: Int, hasNext: Boolean, id: String) =
        """{"page":$page,"limit":1,"hasNextPage":$hasNext,"polls":[{"id":"$id","clubId":"club-1","state":"closed","options":[{"clubBookId":"book-1","voteCount":1}],"totalVotes":1,"createdAt":"2026-01-01T00:00:00Z"}]}"""

    protected fun roundPage(page: Int, hasNext: Boolean, id: String) =
        """{"page":$page,"limit":1,"hasNextPage":$hasNext,"rounds":[{"id":"$id","clubId":"club-1","clubBookId":"book-1","state":"finalized","startsAt":"2026-01-01T00:00:00Z","deadlineAt":"2026-02-01T00:00:00Z","durationDays":31}]}"""

    protected fun pastReadClubBookJson() =
        """{"id":"book-1","clubId":"club-1","state":"past_read","registeredAt":"2026-01-01T00:00:00Z","archivedAt":null,"pastReadAt":"2026-01-02T00:00:00Z","shelfGraceEndsAt":null,"book":{"id":"book-1","source":"google_books","externalId":"external-1","title":"A book"}}"""

    protected fun pastReadReviewPage(page: Int, hasNext: Boolean, clubBookId: String, pending: Boolean) =
        """{"page":$page,"limit":100,"hasNextPage":$hasNext,"reviews":[{"clubBookId":"$clubBookId","membershipId":"membership-1","outcome":"${if (pending) "read" else "not_read"}","pendingReview":$pending,"readingRecordId":${if (pending) "\"record-1\"" else "null"},"readOn":"2026-08-15","pastReadAt":"2026-08-16T00:00:00Z","book":{"id":"book-1","source":"google_books","title":"A book"}}]}"""

    protected fun pastReadReviewJson(pending: Boolean) =
        pastReadReviewPage(1, false, "club-book-1", pending)
            .substringAfter("\"reviews\":[")
            .removeSuffix("]}")

    protected fun readingRecordJson(id: String) =
        """{"id":"$id","userBookId":"user-book-1","status":"completed","confirmationPending":false,"book":{"id":"book-1","source":"google_books","title":"A book"}}"""

    protected fun graceClubBookJson() =
        """{"id":"book-1","clubId":"club-1","state":"available","registeredAt":"2026-01-01T00:00:00Z","archivedAt":null,"pastReadAt":null,"shelfGraceEndsAt":"2026-01-08T00:00:00Z","book":{"id":"book-1","source":"google_books","externalId":"external-1","title":"A book"}}"""

    protected fun readingPage(page: Int, hasNext: Boolean, id: String) =
        """{"page":$page,"limit":100,"hasNextPage":$hasNext,"items":[{"id":"$id","userBookId":"user-book-1","status":"reading","currentPage":1,"totalPagesSnapshot":100,"book":{"id":"book-1","source":"google_books","title":"A book"}}]}"""

    protected fun safetyReportReceipt() =
        """{"reportId":"report-1","status":"open","submittedAt":"2026-01-01T00:00:00Z","closedAt":null,"expiresAt":"2026-01-31T00:00:00Z"}"""
}
