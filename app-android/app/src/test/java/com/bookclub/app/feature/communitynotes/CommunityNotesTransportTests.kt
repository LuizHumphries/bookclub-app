package com.bookclub.app.feature.communitynotes

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.product.ProductRepositoryTestBase
import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.feature.communitynotes.state.CommunityNotesModel
import com.bookclub.app.feature.search.services.BookSearchService
import com.bookclub.app.feature.userbook.models.UserBookAnnotationKind
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Test

class CommunityNotesTransportTests : ProductRepositoryTestBase() {
    @Test fun fullWireTotalDecodesAndTheActualSheetStillCapsItsRequestablePages() = runBlocking {
        credentials.write(CredentialKey.SessionToken, "synthetic-session")
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"page":1,"limit":5,"hasNextPage":true,"total":9007199254740991,"items":[{"noteId":"00000000-0000-4000-8000-000000000001","kind":"review","text":"An anonymous review","restricted":false,"createdAt":"2026-10-26T00:00:00Z","updatedAt":"2026-10-26T00:00:00Z"}]}"""
        ).build())
        val service = BookSearchService(ApiClient(server.url("/"), OkHttpClient(), credentials))
        val model = CommunityNotesModel("book") { id, page, limit ->
            service.communityNotes(id, page, limit, UserBookAnnotationKind.REVIEW)
        }
        model.reload()
        assertEquals(CommunityNotesModel.Phase.Loaded, model.phase)
        assertEquals(9_007_199_254_740_991L, model.total)
        assertEquals(1_000, model.sheetPageCount)
        assertEquals(listOf("00000000-0000-4000-8000-000000000001"), model.sheetNotes.map { it.noteID })
        model.showSheetPage(1_001)
        val request = server.takeRequest()
        assertEquals("/v1/books/book/community-notes", request.url.encodedPath)
        assertEquals("5", request.url.queryParameter("limit"))
        assertEquals("review", request.url.queryParameter("kind"))
        assertEquals(1, server.requestCount)
    }
}
