package com.bookclub.app.app

import com.bookclub.app.core.auth.AuthRepository
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.core.security.InMemoryCredentialStore
import com.bookclub.app.core.settings.AppIconManager
import com.bookclub.app.core.settings.AppPreferences
import com.bookclub.app.feature.readinggoal.services.ReadingGoalService
import com.bookclub.app.core.entitlements.services.EntitlementService
import com.bookclub.app.feature.readinginsights.services.ReadingInsightsService
import com.bookclub.app.feature.libraryimport.services.LibraryImportService
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Interceptor
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.*
import org.junit.Test

internal const val CLUB_ID = "club-1"
internal const val CLUB_BOOK_ID = "club-book-1"
internal const val USER_BOOK_ID = "user-book-1"
internal const val BOOK_ID = "book-1"
internal const val EXTERNAL_BOOK_ID = "google-book-1"
internal const val RECORD_ID = "reading-record-1"
internal const val SHARED_KEY = "$CLUB_ID:$CLUB_BOOK_ID"
internal const val EXPECTED_PAGE = 42
internal const val LIBRARY_IMPORT_ID = "00000000-0000-4000-8000-000000000071"
internal const val PAST_READ_REVIEWS_PATH = "/v1/clubs/$CLUB_ID/past-read-reviews"
internal const val EMPTY_PAST_READ_REVIEWS_RESPONSE =
    """{"page":1,"limit":100,"hasNextPage":false,"reviews":[]}"""

internal class ReadingFixture(
    private val context: android.content.Context,
    private val existingRecord: Boolean,
    private val failCompletion: Boolean,
    private val failClubRefreshAfterMutation: Boolean = false,
    initialReadingGoalTarget: Int? = null,
    private val includeReadingGoalResponses: Boolean = false,
    private val includeLibraryImportResponses: Boolean = false,
    private val failSignOut: Boolean = false,
    failReadingTimeZone: Boolean = false,
    private val includeSearchAddResponses: Boolean = false,
    private val readingStatsAsOfDate: String = "2026-10-08",
) : Interceptor {
    private val lock = Any()
    private val calls = mutableListOf<RecordedCall>()
    private val responseOverrides = mutableMapOf<Pair<String, String>, PlannedResponse>()
    private val responseGates = mutableMapOf<Pair<String, String>, CountDownLatch>()
    private val currentPage = AtomicInteger(if (existingRecord) 11 else 0)
    private var recordCreated = existingRecord
    @Volatile private var readingGoalTarget: Int? = initialReadingGoalTarget
    @Volatile private var importedCompletionYear: Int? = null
    @Volatile private var failLibraryRefresh = false
    @Volatile private var readingTimeZoneFailed = failReadingTimeZone
    @Volatile private var plannedYear: Int? = null
    @Volatile private var plannedYearResponseGate: CountDownLatch? = null
    @Volatile private var failPlannedYear = false
    @Volatile private var readingStatsResponseGate: CountDownLatch? = null
    @Volatile private var readingStatsRequestStarted: CountDownLatch? = null
    @Volatile var plannedYearResponseDelivered = false
        private set

    val completeAttempts: Int
        get() = synchronized(lock) { calls.count { it.method == "POST" && it.path.endsWith("/complete") } }

    private val credentials = InMemoryCredentialStore().also {
        // This is a synthetic in-memory bearer used only to exercise authenticated transport.
        it.write(CredentialKey.SessionToken, "instrumented-test-session")
    }
    private val httpClient = OkHttpClient.Builder().addInterceptor(this).build()
    private val apiClient = ApiClient(
        baseUrl = "http://bookclub.instrumented/".toHttpUrl(),
        httpClient = httpClient,
        credentials = credentials,
    )
    private val authRepository = AuthRepository(apiClient, credentials)
    private val productRepository = ProductRepository(apiClient)

    fun newViewModel(): SessionViewModel = SessionViewModel(
        repository = authRepository,
        productRepository = productRepository,
        readingGoalService = ReadingGoalService(apiClient),
        entitlementService = EntitlementService(apiClient),
        readingInsightsService = ReadingInsightsService(apiClient),
        libraryImportService = LibraryImportService(apiClient),
        copy = ProductCopy.load(context),
        preferences = AppPreferences(context),
        appIconManager = AppIconManager(context),
        notificationRuntime = com.bookclub.app.feature.push.services.AndroidNotificationPermissionRuntime(context),
    ).also { viewModel ->
        // Match MainActivity: every accepted authenticated mutation reaches the session owner.
        apiClient.onMutationSucceeded = viewModel::onAuthenticatedMutationSucceeded
        apiClient.onSessionInvalidated = viewModel::invalidateSession
    }

    fun holdPlannedYearResponse(failing: Boolean = false) {
        failPlannedYear = failing
        plannedYearResponseGate = CountDownLatch(1)
    }

    fun releasePlannedYearResponse() { plannedYearResponseGate?.countDown() }

    fun holdReadingStatsResponse() {
        synchronized(lock) {
            check(readingStatsResponseGate == null) { "Reading stats response is already held" }
            readingStatsResponseGate = CountDownLatch(1)
            readingStatsRequestStarted = CountDownLatch(1)
        }
    }

    fun awaitReadingStatsRequestStarted(timeout: Long = 5, unit: TimeUnit = TimeUnit.SECONDS): Boolean =
        readingStatsRequestStarted?.await(timeout, unit) ?: false

    fun releaseReadingStatsResponse() { readingStatsResponseGate?.countDown() }

    fun close() {
        releasePlannedYearResponse()
        releaseReadingStatsResponse()
        synchronized(lock) { responseGates.values.toList().also { responseGates.clear() } }
            .forEach(CountDownLatch::countDown)
        credentials.delete(CredentialKey.SessionToken)
        httpClient.dispatcher.cancelAll()
        httpClient.dispatcher.executorService.shutdown()
        httpClient.connectionPool.evictAll()
        runCatching { httpClient.cache?.close() }
    }

    fun requestCount(method: String, path: String): Int = synchronized(lock) {
        calls.count { it.method == method && it.path == path }
    }

    fun lastResponseBody(method: String, path: String): String? = synchronized(lock) {
        calls.asReversed()
            .firstOrNull { it.method == method && it.path == path }
            ?.responseBody
    }

    fun progressRequestPage(): Int? = synchronized(lock) {
        calls.asReversed()
            .firstOrNull { it.method == "POST" && it.path.endsWith("/progress") }
            ?.body
            ?.let(::absolutePage)
    }

    fun setReadingGoalTarget(target: Int?) {
        readingGoalTarget = target
    }

    fun completeLibraryImport(year: Int) {
        check(includeLibraryImportResponses)
        importedCompletionYear = year
    }

    fun setReadingTimeZoneFailure(failed: Boolean) { readingTimeZoneFailed = failed }

    fun respond(method: String, path: String, code: Int = 200, body: String) = synchronized(lock) {
        responseOverrides[method to path] = PlannedResponse(code, body)
    }

    fun holdResponse(method: String, path: String) = synchronized(lock) {
        responseGates[method to path] = CountDownLatch(1)
    }

    fun releaseResponse(method: String, path: String) {
        synchronized(lock) { responseGates.remove(method to path) }?.countDown()
    }

    fun requestIndex(method: String, path: String, successfulOnly: Boolean = false): Int = synchronized(lock) {
        calls.indexOfFirst { it.method == method && it.path == path && (!successfulOnly || it.responseCode in 200..299) }
    }

    fun setLibraryRefreshFailure(failed: Boolean) {
        failLibraryRefresh = failed
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val body = requestBody(request)
        val heldResponse = synchronized(lock) { responseGates[request.method to request.url.encodedPath] }
        val planned = synchronized(lock) {
            (responseOverrides[request.method to request.url.encodedPath]
                ?: plan(request.method, request.url.encodedPath, body)).also { response ->
                calls += RecordedCall(
                    method = request.method,
                    path = request.url.encodedPath,
                    body = body,
                    responseBody = response.body,
                    responseCode = response.code,
                )
            }
        }
        check(heldResponse?.await(30, TimeUnit.SECONDS) != false) { "Held HTTP response timed out" }
        if (request.method == "GET" && request.url.encodedPath == "/v1/reading-stats") {
            val gate = readingStatsResponseGate
            if (gate != null) {
                readingStatsRequestStarted?.countDown()
                check(gate.await(30, TimeUnit.SECONDS)) { "Held reading stats response timed out" }
            }
        }
        if (request.method == "PATCH" && request.url.encodedPath == "/v1/user-books/$USER_BOOK_ID") {
            check(plannedYearResponseGate?.await(30, TimeUnit.SECONDS) != false) { "Held planned-year response timed out" }
            plannedYearResponseDelivered = true
        }
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(planned.code)
            .message(if (planned.code in 200..299) "OK" else "Error")
            .body(planned.body.toResponseBody(JSON_MEDIA_TYPE))
            .build()
    }

    private fun plan(method: String, path: String, body: String): PlannedResponse = when {
        method == "GET" && path == "/v1/auth/me" -> json(
            """{"user":{"id":"reader-1","name":"Test Reader","email":"reader@example.test","emailVerified":true},"age":{"ageStatus":"complete","ageBand":"18_plus","ageAssurance":"self_declared","canPurchase":false,"purchaseBlockReason":"AGE_ASSURANCE_INSUFFICIENT"}}""",
        )
        method == "POST" && path == "/v1/auth/sign-out" && failSignOut -> PlannedResponse(503,
            """{"code":"SERVICE_UNAVAILABLE","message":"Sign out intentionally failed"}""")
        path == "/v1/engagement-settings" && readingTimeZoneFailed -> PlannedResponse(503,
            """{"code":"SERVICE_UNAVAILABLE","message":"Timezone synchronization intentionally failed"}""")
        method == "GET" && path == "/v1/badges" -> json("""{"items":[],"families":[]}""")
        method == "GET" && includeSearchAddResponses && path == "/v1/books/search" ->
            json(searchBookPageJson())
        method == "POST" && includeSearchAddResponses && path == "/v1/user-books" -> {
            val externalID = Json.parseToJsonElement(body).jsonObject.getValue("externalId").jsonPrimitive.content
            when (externalID) {
                "google-search-1" -> PlannedResponse(
                    201,
                    searchAddedUserBookJson("added-user-book-1", "search-book-1", "Added Search Book One", externalID),
                )
                "google-search-2" -> PlannedResponse(
                    201,
                    searchAddedUserBookJson("added-user-book-2", "search-book-2", "Added Search Book Two", externalID),
                )
                else -> PlannedResponse(404, """{"code":"NOT_FOUND","message":"unknown search result"}""")
            }
        }
        method == "GET" && includeSearchAddResponses && path == "/v1/user-books/added-user-book-1" ->
            json(searchAddedUserBookJson("added-user-book-1", "search-book-1", "Added Search Book One", "google-search-1"))
        method == "GET" && includeSearchAddResponses && path == "/v1/user-books/added-user-book-2" ->
            json(searchAddedUserBookJson("added-user-book-2", "search-book-2", "Added Search Book Two", "google-search-2"))
        method == "GET" && path == "/v1/engagement-settings" -> json(engagementSettingsJson())
        method == "PATCH" && path == "/v1/engagement-settings" -> json(engagementSettingsJson())
        method == "GET" && includeReadingGoalResponses && path == "/v1/reading-calendar" -> json("""{"days":[]}""")
        method == "GET" && includeReadingGoalResponses && path == "/v1/reading-stats" -> json(
            """{"timeZone":"UTC","asOfDate":"$readingStatsAsOfDate","pagesAdvanced":10,"activeDays":3,"currentStreak":3,"longestStreak":3,"flameTier":"ember","completedBooks":0,"currentClubs":0}""",
        )
        method == "GET" && includeReadingGoalResponses && path.startsWith("/v1/reading-goals/") -> {
            val year = path.substringAfterLast('/').toInt()
            val target = readingGoalTarget?.toString() ?: "null"
            val finishedCount = if (importedCompletionYear == year) 1 else 0
            val finished = if (finishedCount == 1) {
                """[{"readingRecordId":"$RECORD_ID","userBookId":"$USER_BOOK_ID","bookId":"$BOOK_ID","title":"The Shared Book","coverImageUrl":null}]"""
            } else "[]"
            json(
                """{"year":$year,"targetBooks":$target,"finishedCount":$finishedCount,"pace":null,"reachedAt":null,"plannedAndFinished":0,"finishedBooks":{"items":$finished,"page":1,"limit":20,"hasNextPage":false},"plannedBooks":{"items":[],"page":1,"limit":20,"hasNextPage":false}}""",
            )
        }
        method == "GET" && includeLibraryImportResponses && path == "/v1/imports/$LIBRARY_IMPORT_ID" -> json(
            """{"id":"$LIBRARY_IMPORT_ID","source":"goodreads","status":"completed","totalRows":1,"processedRows":1,"importedRows":1,"skippedRows":0,"unmatchedRows":0,"failureCode":null,"createdAt":"2026-10-25T00:00:00Z","completedAt":"2026-10-25T00:01:00Z"}""",
        )
        method == "GET" && path == "/v1/user-books" && failLibraryRefresh -> PlannedResponse(
            503,
            """{"code":"DATABASE_BAD_CONNECTION","message":"Library refresh intentionally failed"}""",
        )
        method == "GET" && path == "/v1/user-books" -> json(
            """{"items":[${userBookJson()}],"page":1,"limit":100,"hasNextPage":false}""",
        )
        method == "GET" && path == "/v1/reading-records" -> json(
            """{"items":${if (recordCreated) "[${readingRecordJson()}]" else "[]"},"page":1,"limit":100,"hasNextPage":false}""",
        )
        method == "GET" && path == "/v1/clubs" -> json(clubsSummaryJson())
        method == "GET" && path == "/v1/clubs/$CLUB_ID" -> if (
            failClubRefreshAfterMutation && currentPage.get() == EXPECTED_PAGE
        ) {
            PlannedResponse(
                503,
                """{"code":"DATABASE_BAD_CONNECTION","message":"Club refresh intentionally failed"}""",
            )
        } else {
            json(clubJson())
        }
        method == "GET" && path == PAST_READ_REVIEWS_PATH -> json(EMPTY_PAST_READ_REVIEWS_RESPONSE)
        method == "GET" && path == "/v1/clubs/$CLUB_ID/memberships" -> json(membershipsJson())
        method == "GET" && path == "/v1/clubs/$CLUB_ID/club-books" -> json(clubBooksJson())
        method == "GET" && path == "/v1/clubs/$CLUB_ID/readings" -> json(readingsJson())
        method == "GET" && path == "/v1/clubs/$CLUB_ID/club-books/$CLUB_BOOK_ID/shared" -> json(sharedBookJson())
        method == "GET" && path == "/v1/clubs/$CLUB_ID/club-books/$CLUB_BOOK_ID/annotations" -> json(sharedAnnotationsJson())
        method == "GET" && path == "/v1/clubs/$CLUB_ID/shared-reading-rounds" -> json(roundsJson())
        method == "GET" && path == "/v1/clubs/$CLUB_ID/shared-reading-polls" -> json(
            """{"polls":[],"page":1,"limit":100,"hasNextPage":false}""",
        )
        method == "PATCH" && path == "/v1/user-books/$USER_BOOK_ID" -> {
            if (failPlannedYear) PlannedResponse(503, """{"code":"DATABASE_BAD_CONNECTION","message":"Planned year intentionally failed"}""")
            else {
                plannedYear = Json.parseToJsonElement(body).jsonObject["plannedYear"]?.jsonPrimitive?.content?.toIntOrNull()
                json(userBookJson())
            }
        }
        method == "POST" && path == "/v1/user-books/$USER_BOOK_ID/reading-records" -> {
            recordCreated = true
            PlannedResponse(201, readingRecordJson())
        }
        method == "POST" && path == "/v1/reading-records/$RECORD_ID/progress" -> {
            val page = absolutePage(body)
            currentPage.set(page)
            recordCreated = true
            json(readingRecordJson())
        }
        method == "POST" && path == "/v1/reading-records/$RECORD_ID/complete" -> {
            if (failCompletion) {
                PlannedResponse(
                    500,
                    """{"code":"INTERNAL_SERVER_ERROR","message":"completion intentionally failed"}""",
                )
            } else {
                json(readingRecordJson(status = "completed", page = currentPage.get()))
            }
        }
        else -> PlannedResponse(404, """{"code":"NOT_FOUND","message":"unhandled test route"}""")
    }

    private fun clubsSummaryJson(): String =
        """[${clubIdentityJson(includeSummary = true)}]"""

    private fun engagementSettingsJson(): String =
        """{"timeZone":"UTC","streakReminderEnabled":true,"streakReminderLocalHour":20,"newClubBookNotificationsEnabled":true,"milestoneNotificationEnabled":true,"lastPresentedChangelogSequence":3}"""

    private fun clubIdentityJson(includeSummary: Boolean): String = buildString {
        append(
            """{"id":"$CLUB_ID","name":"Shared Readers","description":null,"avatarPreset":null,"closedAt":null,"allowsReadingImport":true,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z","state":"open","readingMode":"shared_reading","sharedReadingDurationDays":30,"lateJoinPolicy":"join_current","viewerMembership":${membershipJson()},"availableActions":["edit_club","delete_club"]""",
        )
        if (includeSummary) {
            append(
                """, "summary":{"memberCount":1,"bookCount":1,"bookConnections":[{"bookId":"$BOOK_ID","externalId":"$EXTERNAL_BOOK_ID","hasViewerReading":true}],"viewerReading":{"clubBookId":"$CLUB_BOOK_ID","book":${bookJson()},"trackedPages":${currentPage.get()},"readerCount":1}}""",
            )
        }
        append('}')
    }

    private fun clubJson(): String = clubIdentityJson(includeSummary = false)

    private fun membershipsJson(): String =
        """{"memberships":[${membershipJson()}],"policy":{"maxMembershipsPerClub":5,"totalMemberships":1}}"""

    private fun membershipJson(): String =
        """{"id":"membership-1","role":"owner","state":"active","joinedAt":"2026-09-01T00:00:00Z","blockedAt":null,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z","user":{"id":"reader-1","name":"Test Reader"},"availableActions":["edit"]}"""

    private fun clubBooksJson(): String =
        """{"clubBooks":[{"id":"$CLUB_BOOK_ID","clubId":"$CLUB_ID","state":"available","book":${bookJson()}}],"policy":{"maxAvailableClubBooks":5,"availableClubBooks":1},"page":1,"limit":100,"hasNextPage":false}"""

    private fun readingsJson(): String =
        """{"readings":[{"id":"club-reading-1","clubMembershipId":"membership-1","clubBookId":"$CLUB_BOOK_ID","lifecycle":"active","trackedPages":${currentPage.get()}}]}"""

    private fun sharedBookJson(): String =
        """[{"membershipId":"other-membership","user":{"id":"other-reader","name":"Other Reader"},"rating":4.0,"trackedPages":${currentPage.get()},"notesRestricted":false}]"""

    private fun sharedAnnotationsJson(): String =
        """{"items":[{"annotationId":"annotation-1","author":{"membershipId":"other-membership","profile":{"userId":"other-reader","displayName":"Other Reader","image":null}},"kind":"review","text":"A shared note","reaction":null,"page":12,"totalPagesSnapshot":300,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z","visibility":"club","notesRestricted":false,"profileRestricted":false}],"page":1,"limit":100,"hasNextPage":false}"""

    private fun roundsJson(): String =
        """{"rounds":[{"id":"round-1","clubId":"$CLUB_ID","clubBookId":"$CLUB_BOOK_ID","state":"active","startsAt":"2026-09-01T00:00:00Z","deadlineAt":"2026-10-01T00:00:00Z","durationDays":30,"lateJoinPolicySnapshot":"join_current","startedAt":"2026-09-01T00:00:00Z","finalizedAt":null,"readings":[{"id":"club-reading-1","clubMembershipId":"membership-1","clubBookId":"$CLUB_BOOK_ID","lifecycle":"active","trackedPages":${currentPage.get()}}]}],"page":1,"limit":100,"hasNextPage":false}"""

    private fun userBookJson(): String =
        """{"id":"$USER_BOOK_ID","origin":"personal","plannedYear":${plannedYear?.toString() ?: "null"},"rating":null,"notes":[],"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z","book":${bookJson()}}"""

    private fun searchBookPageJson(): String =
        """{"items":[{"id":"search-book-1","source":"google_books","externalId":"google-search-1","title":"Added Search Book One","authors":["Writer One"],"pageCount":210},{"id":"search-book-2","source":"google_books","externalId":"google-search-2","title":"Added Search Book Two","authors":["Writer Two"],"pageCount":180}],"page":1,"hasNextPage":false}"""

    private fun searchAddedUserBookJson(id: String, bookID: String, title: String, externalID: String): String =
        """{"id":"$id","origin":"personal","rating":null,"plannedYear":null,"notes":[],"annotations":[],"createdAt":"2026-10-26T12:00:00Z","updatedAt":"2026-10-26T12:00:00Z","book":{"id":"$bookID","source":"google_books","externalId":"$externalID","title":"$title","authors":["Author"],"pageCount":210}}"""

    private fun readingRecordJson(
        status: String = "reading",
        page: Int = currentPage.get(),
    ): String =
        """{"id":"$RECORD_ID","userBookId":"$USER_BOOK_ID","status":"$status","currentPage":$page,"totalPagesSnapshot":300,"startedAt":"2026-09-01T00:00:00Z","pausedAt":null,"completedAt":${if (status == "completed") "\"2026-09-10T00:00:00Z\"" else "null"},"abandonedAt":null,"declaredCompletionDate":null,"entryMode":"live","origin":"personal","createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-10T00:00:00Z","book":${bookJson()}}"""

    private fun bookJson(): String =
        """{"id":"$BOOK_ID","source":"google_books","externalId":"$EXTERNAL_BOOK_ID","title":"The Shared Book","authors":["An Author"],"pageCount":300}"""

    private fun json(body: String): PlannedResponse = PlannedResponse(200, body)

    private fun requestBody(request: Request): String {
        val requestBody = request.body ?: return ""
        return Buffer().also { requestBody.writeTo(it) }.readUtf8()
    }

    private fun absolutePage(body: String): Int =
        Json.parseToJsonElement(body)
            .jsonObject["page"]
            ?.jsonPrimitive
            ?.int
            ?: error("Progress request did not include an absolute page: $body")

    private data class PlannedResponse(val code: Int, val body: String)

    private data class RecordedCall(
        val method: String,
        val path: String,
        val body: String,
        val responseBody: String,
        val responseCode: Int,
    )

    private companion object {
        val JSON_MEDIA_TYPE = "application/json".toMediaType()
    }
}
