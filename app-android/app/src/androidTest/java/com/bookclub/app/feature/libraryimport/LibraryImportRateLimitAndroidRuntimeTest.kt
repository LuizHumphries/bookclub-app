package com.bookclub.app.feature.libraryimport

import android.content.Context
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.core.security.InMemoryCredentialStore
import com.bookclub.app.core.settings.AppPreferences
import com.bookclub.app.feature.libraryimport.services.LibraryImportService
import com.bookclub.app.feature.libraryimport.store.LibraryImportStore
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.HeldCertificate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LibraryImportRateLimitAndroidRuntimeTest {
    @Test
    fun rateLimitedRealApiUploadRetainsExactCsvForExplicitRetry() = runBlocking {
        val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
        val accountID = "android-429-${UUID.randomUUID()}"
        val csv = "Title,Author\nSynthetic title,Reader\n".toByteArray(Charsets.UTF_8)
        val csvFile = File(context.cacheDir, "synthetic-goodreads-${UUID.randomUUID()}.csv")
        csvFile.writeBytes(csv)
        val heldCertificate = HeldCertificate.Builder()
            .addSubjectAlternativeName("localhost")
            .addSubjectAlternativeName("127.0.0.1")
            .build()
        val serverCertificates = HandshakeCertificates.Builder()
            .heldCertificate(heldCertificate)
            .build()
        val trustedCertificates = HandshakeCertificates.Builder()
            .addTrustedCertificate(heldCertificate.certificate)
            .build()
        val server = MockWebServer()
        server.useHttps(serverCertificates.sslSocketFactory())
        server.start()
        val preferences = AppPreferences(context)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            server.enqueue(
                MockResponse.Builder()
                    .code(429)
                    .addHeader("Retry-After", "11")
                    .body("""{"code":"TOO_MANY_REQUESTS","message":"Retry later."}""")
                    .build(),
            )
            server.enqueue(
                MockResponse.Builder()
                    .code(202)
                    .body(
                        """{"id":"job-429-retry","source":"goodreads","status":"queued","totalRows":1,"processedRows":0,"importedRows":0,"skippedRows":0,"unmatchedRows":0,"createdAt":"2026-10-25T00:00:00Z","completedAt":null}""",
                    )
                    .build(),
            )
            val credentials = InMemoryCredentialStore().apply {
                write(CredentialKey.SessionToken, "synthetic-test-session")
            }
            val client = OkHttpClient.Builder()
                .sslSocketFactory(trustedCertificates.sslSocketFactory(), trustedCertificates.trustManager)
                .build()
            val service = LibraryImportService(ApiClient(server.url("/"), client, credentials))
            val store = LibraryImportStore(
                service = service,
                session = { "synthetic-session-generation" },
                accountID = { accountID },
                preferences = preferences,
                scope = scope,
                search = { emptyList() },
                onLibraryChanged = { true },
                onPerkRejected = {},
            )

            val attempt = requireNotNull(store.beginFileSelection())
            store.readSelectedFile(Uri.fromFile(csvFile), attempt, context.contentResolver)

            assertEquals("upload", store.uiState.error)
            assertTrue("429 must preserve the selected bytes for explicit retry", store.uiState.canRetryUpload)
            val firstRequest = server.takeRequest()
            assertEquals("POST", firstRequest.method)
            assertEquals(csv.toString(Charsets.UTF_8), csvPart(firstRequest))

            store.retryUpload()

            val retryRequest = server.takeRequest()
            assertEquals("POST", retryRequest.method)
            assertEquals(csv.toString(Charsets.UTF_8), csvPart(retryRequest))
            assertEquals("job-429-retry", store.uiState.snapshot?.id)
            assertFalse(store.uiState.canRetryUpload)
            assertFalse(store.uiState.isUploading)
        } finally {
            preferences.removeLibraryImportID(accountID)
            scope.cancel()
            csvFile.delete()
            server.close()
        }
    }

    private fun csvPart(request: mockwebserver3.RecordedRequest): String {
        val boundary = requireNotNull(request.headers["Content-Type"])
            .substringAfter("boundary=")
            .trim('"')
        val body = requireNotNull(request.body).utf8()
        val contentStart = body.indexOf("\r\n\r\n") + 4
        val contentEnd = body.indexOf("\r\n--$boundary", startIndex = contentStart)
        assertTrue("Multipart CSV part was missing", contentStart >= 4 && contentEnd >= contentStart)
        return body.substring(contentStart, contentEnd)
    }
}
