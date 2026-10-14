package com.bookclub.app.app
import android.graphics.Bitmap
import android.graphics.Color
import android.view.KeyEvent
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bookclub.app.MainActivity
import com.bookclub.app.core.auth.AuthRepository
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.core.security.InMemoryCredentialStore
import com.bookclub.app.core.settings.AppIconManager
import com.bookclub.app.core.settings.AppPreferences
import com.bookclub.app.core.settings.ProfileImageStore
import com.bookclub.app.feature.clubs.displayName
import com.bookclub.app.feature.clubs.invitations.memberCount
import com.bookclub.app.ui.BookclubActions
import com.bookclub.app.ui.BookclubApp
import com.bookclub.app.ui.theme.BookclubTheme
import java.io.ByteArrayOutputStream
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
private const val CLUB_ID = "club-1"
private const val CLUB_BOOK_ID = "club-book-1"
private const val USER_BOOK_ID = "user-book-1"
private const val BOOK_ID = "book-1"
private const val EXTERNAL_BOOK_ID = "google-book-1"
private const val RECORD_ID = "reading-record-1"
private const val SHARED_KEY = "$CLUB_ID:$CLUB_BOOK_ID"
private const val EXPECTED_PAGE = 42
private const val PAST_READ_REVIEWS_PATH = "/v1/clubs/$CLUB_ID/past-read-reviews"
private const val EMPTY_PAST_READ_REVIEWS_RESPONSE =
    """{"page":1,"limit":100,"hasNextPage":false,"reviews":[]}"""

/**
 * Exercises the real Android session wiring against a deterministic in-process HTTP seam.
 * The seam keeps the response projections stateful so the assertions observe convergence
 * after the accepted mutation, rather than only checking that a command was dispatched.
 */
@RunWith(AndroidJUnit4::class)
class ReadingMutationRefreshAndroidRuntimeTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    @Test
    fun acceptedPageUpdatesPersonalBookAndRefreshesLoadedClubProjections() = runBlocking {
        val fixture = ReadingFixture(context, existingRecord = true, failCompletion = false)
        val viewModelHandle = newViewModel(fixture)
        val viewModel = viewModelHandle.viewModel
        try {
            awaitInitialProduct(viewModel)
            awaitState(viewModel, "past-read reviews request settled") { state ->
                state.product.clubs.pastReadReviewStates[CLUB_ID] in setOf(
                    PastReadReviewsLoadState.Loaded,
                    PastReadReviewsLoadState.Failed,
                )
            }
            assertEquals(1, fixture.requestCount("GET", PAST_READ_REVIEWS_PATH))
            assertEquals(
                EMPTY_PAST_READ_REVIEWS_RESPONSE,
                fixture.lastResponseBody("GET", PAST_READ_REVIEWS_PATH),
            )

            runOnMain { viewModel.openDetail(AppRoute.ClubBook(CLUB_ID, CLUB_BOOK_ID)) }
            awaitState(viewModel, "Club detail and shared vault") { state ->
                state.product.clubs.snapshots[CLUB_ID]?.books?.any { it.id == CLUB_BOOK_ID } == true &&
                    SHARED_KEY in state.product.clubs.sharedEntries &&
                    CLUB_ID !in state.product.clubs.loadingClubIds &&
                    SHARED_KEY !in state.product.clubs.sharedLoadingKeys &&
                    state.product.clubs.pastReadReviewStates[CLUB_ID] == PastReadReviewsLoadState.Loaded &&
                    state.product.clubs.pastReadReviews[CLUB_ID].orEmpty().none { it.pendingReview }
            }

            val summaryRequestsBefore = fixture.requestCount("GET", "/v1/clubs")
            val snapshotRequestsBefore = fixture.requestCount("GET", "/v1/clubs/$CLUB_ID")
            val sharedRequestsBefore = fixture.requestCount(
                "GET",
                "/v1/clubs/$CLUB_ID/club-books/$CLUB_BOOK_ID/shared",
            )
            val annotationRequestsBefore = fixture.requestCount(
                "GET",
                "/v1/clubs/$CLUB_ID/club-books/$CLUB_BOOK_ID/annotations",
            )
            val roundRequestsBefore = fixture.requestCount(
                "GET",
                "/v1/clubs/$CLUB_ID/shared-reading-rounds",
            )

            runOnMain { viewModel.updateBookPage(USER_BOOK_ID, EXPECTED_PAGE, finish = false) }

            val refreshed = awaitState(viewModel, "accepted page and Club refresh") { state ->
                val entry = state.product.library.entries.firstOrNull { it.id == USER_BOOK_ID }
                val summary = state.product.clubs.summaries[CLUB_ID]
                val snapshot = state.product.clubs.snapshots[CLUB_ID]
                val round = state.product.clubs.sharedReadingRounds[CLUB_ID]
                    ?.firstOrNull { it.id == "round-1" }
                val sharedEntry = state.product.clubs.sharedEntries[SHARED_KEY]
                    ?.firstOrNull { it.membershipId == "other-membership" }
                entry?.currentPage == EXPECTED_PAGE &&
                    summary?.viewerReading?.trackedPages == EXPECTED_PAGE &&
                    snapshot?.readings?.firstOrNull { it.id == "club-reading-1" }?.trackedPages == EXPECTED_PAGE &&
                    round?.readings?.firstOrNull { it.id == "club-reading-1" }?.trackedPages == EXPECTED_PAGE &&
                    sharedEntry?.trackedPages == EXPECTED_PAGE &&
                    state.product.library.mutatingIds.isEmpty() &&
                    state.product.library.operationErrors.isEmpty() &&
                    !state.product.library.isLoading &&
                    !state.product.clubs.isLoadingList &&
                    CLUB_ID !in state.product.clubs.loadingClubIds &&
                    SHARED_KEY !in state.product.clubs.sharedLoadingKeys &&
                    CLUB_ID !in state.product.clubs.sharedReadingLoadingClubIds &&
                    state.product.clubs.pastReadReviewStates[CLUB_ID] == PastReadReviewsLoadState.Loaded &&
                    state.product.clubs.pastReadReviews[CLUB_ID].orEmpty().none { it.pendingReview }
            }

            val entry = requireNotNull(refreshed.product.library.entries.first { it.id == USER_BOOK_ID })
            assertEquals(EXPECTED_PAGE, entry.currentPage)
            assertEquals(0, fixture.requestCount("POST", "/v1/user-books/$USER_BOOK_ID/reading-records"))
            assertEquals(1, fixture.requestCount("POST", "/v1/reading-records/$RECORD_ID/progress"))
            assertEquals(
                EXPECTED_PAGE,
                fixture.progressRequestPage(),
            )

            // The state became current through the mutation's automatic refresh fan-out.
            assertTrue(fixture.requestCount("GET", "/v1/clubs") > summaryRequestsBefore)
            assertTrue(fixture.requestCount("GET", "/v1/clubs/$CLUB_ID") > snapshotRequestsBefore)
            assertTrue(
                fixture.requestCount(
                    "GET",
                    "/v1/clubs/$CLUB_ID/club-books/$CLUB_BOOK_ID/shared",
                ) > sharedRequestsBefore,
            )
            assertTrue(
                fixture.requestCount(
                    "GET",
                    "/v1/clubs/$CLUB_ID/club-books/$CLUB_BOOK_ID/annotations",
                ) > annotationRequestsBefore,
            )
            assertTrue(
                fixture.requestCount("GET", "/v1/clubs/$CLUB_ID/shared-reading-rounds") > roundRequestsBefore,
            )
        } finally {
            runOnMain { viewModelHandle.store.clear() }
            fixture.close()
        }
    }

    @Test
    fun acceptedProgressSurvivesSeparateCompleteFailureWithoutRepostingProgress() = runBlocking {
        val fixture = ReadingFixture(
            context,
            existingRecord = true,
            failCompletion = true,
            failClubRefreshAfterMutation = true,
        )
        val viewModelHandle = newViewModel(fixture)
        val viewModel = viewModelHandle.viewModel
        try {
            awaitInitialProduct(viewModel)

            runOnMain { viewModel.updateBookPage(USER_BOOK_ID, EXPECTED_PAGE, finish = true) }

            val failed = awaitState(viewModel, "accepted progress and failed completion") { state ->
                val entry = state.product.library.entries.firstOrNull { it.id == USER_BOOK_ID }
                entry?.currentPage == EXPECTED_PAGE &&
                    entry.status == com.bookclub.app.core.product.ReadingStatus.Reading &&
                    USER_BOOK_ID in state.product.library.operationErrors &&
                    USER_BOOK_ID !in state.product.library.mutatingIds &&
                    !state.product.library.isLoading &&
                    !state.product.clubs.isLoadingList &&
                    state.product.clubs.detailErrors[CLUB_ID] != null
            }

            // Let any concurrent refresh callbacks settle before checking for an accidental
            // second progress write.
            delay(200)
            val entry = requireNotNull(failed.product.library.entries.first { it.id == USER_BOOK_ID })
            assertEquals(EXPECTED_PAGE, entry.currentPage)
            assertEquals(com.bookclub.app.core.product.ReadingStatus.Reading, entry.status)
            assertEquals(0, fixture.requestCount("POST", "/v1/user-books/$USER_BOOK_ID/reading-records"))
            assertEquals(1, fixture.requestCount("POST", "/v1/reading-records/$RECORD_ID/progress"))
            assertEquals(1, fixture.requestCount("POST", "/v1/reading-records/$RECORD_ID/complete"))
            assertEquals(EXPECTED_PAGE, fixture.progressRequestPage())
            assertEquals(1, fixture.completeAttempts)
        } finally {
            runOnMain { viewModelHandle.store.clear() }
            fixture.close()
        }
    }

    @Test
    fun clubSettingsDraftSurvivesRulesAndDeleteCancelUntilExplicitCancel() = runBlocking {
        val fixture = ReadingFixture(context, existingRecord = true, failCompletion = false)
        val viewModelHandle = newViewModel(fixture)
        val viewModel = viewModelHandle.viewModel
        val clubPatchPath = "/v1/clubs/$CLUB_ID"
        try {
            awaitInitialProduct(viewModel)
            runOnMain { viewModel.loadClub(CLUB_ID) }
            awaitState(viewModel, "Club settings projection") { state ->
                state.product.clubs.snapshots.containsKey(CLUB_ID) &&
                    CLUB_ID !in state.product.clubs.loadingClubIds
            }

            val copy = ProductCopy.load(context)
            val actions = BookclubActions(
                showSheet = viewModel::showSheet,
                dismissSheet = viewModel::dismissSheet,
                selectClubSettingsImage = viewModel::selectClubSettingsImage,
                removeClubSettingsImage = viewModel::removeClubSettingsImage,
                updateClubSettingsDraft = viewModel::updateClubSettingsDraft,
                updateClubSettings = viewModel::updateClubSettings,
                deleteClub = viewModel::deleteClub,
            )
            val activityScenario = ActivityScenario.launch(MainActivity::class.java)
            try {
                activityScenario.onActivity { activity ->
                    activity.setContent {
                        val state by viewModel.state.collectAsState()
                        BookclubTheme {
                            BookclubApp(state = state, copy = copy, actions = actions)
                        }
                    }
                }
                runOnMain { actions.showSheet(ProductSheet.ClubSettings(CLUB_ID)) }
                val opened = awaitState(viewModel, "Club settings sheet and draft") { state ->
                    state.product.sheet == ProductSheet.ClubSettings(CLUB_ID) &&
                        state.product.clubs.settingsDraft?.clubId == CLUB_ID
                }
                val originalDraft = requireNotNull(opened.product.clubs.settingsDraft)
                val editedDraft = originalDraft.copy(
                    name = "Edited Reading Room",
                    description = "Updated draft description",
                    nameWasEdited = true,
                    descriptionWasEdited = true,
                    allowsReadingImport = false,
                    readingMode = "free_choice",
                    sharedReadingDurationDays = 31,
                    lateJoinPolicy = "wait_for_next",
                )
                runOnMain {
                    var draft = originalDraft.copy(name = editedDraft.name, nameWasEdited = true)
                    actions.updateClubSettingsDraft(draft)
                    draft = draft.copy(
                        description = editedDraft.description,
                        descriptionWasEdited = true,
                    )
                    actions.updateClubSettingsDraft(draft)
                    draft = draft.copy(allowsReadingImport = editedDraft.allowsReadingImport)
                    actions.updateClubSettingsDraft(draft)
                    draft = draft.copy(readingMode = editedDraft.readingMode)
                    actions.updateClubSettingsDraft(draft)
                    draft = draft.copy(
                        sharedReadingDurationDays = editedDraft.sharedReadingDurationDays,
                    )
                    actions.updateClubSettingsDraft(draft)
                    draft = draft.copy(lateJoinPolicy = editedDraft.lateJoinPolicy)
                    actions.updateClubSettingsDraft(draft)
                    actions.selectClubSettingsImage(CLUB_ID, clubImagePng())
                }
                val edited = awaitState(viewModel, "edited Club settings and staged image") { state ->
                    state.product.clubs.settingsDraft == editedDraft &&
                        state.product.clubs.settingsImageReferences[CLUB_ID] != null
                }
                val stagedImage = requireNotNull(edited.product.clubs.settingsImageReferences[CLUB_ID])

                runOnMain { actions.showSheet(ProductSheet.ClubRulesInfo) }
                awaitState(viewModel, "Rules sheet over Club settings") { state ->
                    state.product.sheet == ProductSheet.ClubRulesInfo &&
                        state.product.clubs.settingsDraft == editedDraft
                }
                pressBackUntilSheet(viewModel, ProductSheet.ClubSettings(CLUB_ID))
                val returnedFromRules = awaitState(viewModel, "Back to Club settings") { state ->
                    state.product.sheet == ProductSheet.ClubSettings(CLUB_ID) &&
                        state.product.clubs.settingsDraft == editedDraft &&
                        state.product.clubs.settingsImageReferences[CLUB_ID] == stagedImage
                }
                assertEquals(editedDraft, returnedFromRules.product.clubs.settingsDraft)
                assertEquals(0, fixture.requestCount("PATCH", clubPatchPath))

                runOnMain { actions.showSheet(ProductSheet.ClubDelete(CLUB_ID)) }
                awaitState(viewModel, "nested Club delete confirmation") { state ->
                    state.product.sheet == ProductSheet.ClubDelete(CLUB_ID) &&
                        state.product.clubs.settingsDraft == editedDraft
                }
                runOnMain { actions.dismissSheet() }
                val returnedFromDeleteCancel = awaitState(viewModel, "delete cancel returns to settings") { state ->
                    state.product.sheet == ProductSheet.ClubSettings(CLUB_ID) &&
                        state.product.clubs.settingsDraft == editedDraft &&
                        state.product.clubs.settingsImageReferences[CLUB_ID] == stagedImage
                }
                assertEquals(editedDraft, returnedFromDeleteCancel.product.clubs.settingsDraft)
                assertEquals(0, fixture.requestCount("PATCH", clubPatchPath))
                assertEquals(0, fixture.requestCount("DELETE", clubPatchPath))

                runOnMain { actions.dismissSheet() }
                val canceled = awaitState(viewModel, "explicit settings Cancel retires its draft") { state ->
                    state.product.sheet == null &&
                        state.product.clubs.settingsDraft == null &&
                        !state.product.clubs.settingsImageReferences.containsKey(CLUB_ID)
                }
                assertTrue(canceled.product.clubs.snapshots.containsKey(CLUB_ID))
                assertTrue(canceled.product.clubs.summaries.containsKey(CLUB_ID))
                assertEquals(0, fixture.requestCount("PATCH", clubPatchPath))

                runOnMain { actions.showSheet(ProductSheet.ClubSettings(CLUB_ID)) }
                val reopened = awaitState(viewModel, "reopened settings use the unchanged Club projection") { state ->
                    state.product.sheet == ProductSheet.ClubSettings(CLUB_ID) &&
                        state.product.clubs.settingsDraft?.clubId == CLUB_ID
                }
                assertEquals(originalDraft, reopened.product.clubs.settingsDraft)
                assertFalse(reopened.product.clubs.settingsImageReferences.containsKey(CLUB_ID))
                assertEquals(0, fixture.requestCount("PATCH", clubPatchPath))
            } finally {
                activityScenario.close()
            }
        } finally {
            runOnMain { viewModelHandle.store.clear() }
            fixture.close()
        }
    }

    private fun runOnMain(block: () -> Unit) {
        instrumentation.runOnMainSync(block)
        instrumentation.waitForIdleSync()
    }

    private fun newViewModel(fixture: ReadingFixture): ViewModelHandle {
        val store = ViewModelStore()
        lateinit var viewModel: SessionViewModel
        runOnMain {
            viewModel = fixture.newViewModel()
            store.put("reading-mutation-test", viewModel)
        }
        return ViewModelHandle(store, viewModel)
    }

    private suspend fun awaitInitialProduct(viewModel: SessionViewModel) {
        awaitState(viewModel, "authenticated initial product") { state ->
            state.session is SessionState.Authenticated &&
                state.product.library.entries.any { it.id == USER_BOOK_ID } &&
                state.product.clubs.summaries.containsKey(CLUB_ID) &&
                !state.product.library.isInitialLoad &&
                !state.product.library.isLoading &&
                !state.product.clubs.isLoadingList
        }
    }

    private suspend fun awaitState(
        viewModel: SessionViewModel,
        description: String,
        predicate: (BookclubUiState) -> Boolean,
    ): BookclubUiState = try {
        withTimeout(20_000) { viewModel.state.first(predicate) }
    } catch (error: TimeoutCancellationException) {
        throw AssertionError("$description timed out; state=${viewModel.state.value}", error)
    }

    private suspend fun pressBackUntilSheet(viewModel: SessionViewModel, target: ProductSheet) {
        repeat(3) {
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            try {
                withTimeout(2_000) { viewModel.state.first { it.product.sheet == target } }
                return
            } catch (_: TimeoutCancellationException) {
                // A first Back may dismiss the keyboard before the modal's Back handler.
            }
        }
        throw AssertionError("Back did not return to $target; state=${viewModel.state.value}")
    }

    private data class ViewModelHandle(
        val store: ViewModelStore,
        val viewModel: SessionViewModel,
    )

    private fun clubImagePng(): ByteArray {
        val bitmap = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        return try {
            bitmap.eraseColor(Color.CYAN)
            ByteArrayOutputStream().use { output ->
                assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output))
                output.toByteArray()
            }
        } finally {
            bitmap.recycle()
        }
    }
}

private class ReadingFixture(
    private val context: android.content.Context,
    private val existingRecord: Boolean,
    private val failCompletion: Boolean,
    private val failClubRefreshAfterMutation: Boolean = false,
) : Interceptor {
    private val lock = Any()
    private val calls = mutableListOf<RecordedCall>()
    private val currentPage = AtomicInteger(if (existingRecord) 11 else 0)
    private var recordCreated = existingRecord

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
        copy = ProductCopy.load(context),
        preferences = AppPreferences(context),
        appIconManager = AppIconManager(context),
        profileImages = ProfileImageStore(context),
    )

    fun close() {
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

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val body = requestBody(request)
        val planned = synchronized(lock) {
            plan(request.method, request.url.encodedPath, body).also { response ->
                calls += RecordedCall(
                    method = request.method,
                    path = request.url.encodedPath,
                    body = body,
                    responseBody = response.body,
                )
            }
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
            """{"user":{"id":"reader-1","name":"Test Reader","email":"reader@example.test","emailVerified":true}}""",
        )
        method == "GET" && path == "/v1/badges" -> json("""{"items":[],"families":[]}""")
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

    private fun clubIdentityJson(includeSummary: Boolean): String = buildString {
        append(
            """{"id":"$CLUB_ID","name":"Shared Readers","state":"open","readingMode":"shared_reading","sharedReadingDurationDays":30,"lateJoinPolicy":"join_current","viewerMembership":${membershipJson()},"availableActions":["edit"]""",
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
        """{"id":"membership-1","role":"owner","state":"active","user":{"id":"reader-1","name":"Test Reader"},"availableActions":["edit"]}"""

    private fun clubBooksJson(): String =
        """{"clubBooks":[{"id":"$CLUB_BOOK_ID","clubId":"$CLUB_ID","state":"available","book":${bookJson()}}],"policy":{"maxAvailableClubBooks":5,"availableClubBooks":1},"page":1,"limit":100,"hasNextPage":false}"""

    private fun readingsJson(): String =
        """{"readings":[{"id":"club-reading-1","clubMembershipId":"membership-1","clubBookId":"$CLUB_BOOK_ID","lifecycle":"active","trackedPages":${currentPage.get()}}]}"""

    private fun sharedBookJson(): String =
        """[{"membershipId":"other-membership","user":{"id":"other-reader","name":"Other Reader"},"rating":4.0,"trackedPages":${currentPage.get()},"notesRestricted":false}]"""

    private fun sharedAnnotationsJson(): String =
        """{"items":[{"annotationId":"annotation-1","author":{"membershipId":"other-membership","profile":{"userId":"other-reader","displayName":"Other Reader","image":null}},"text":"A shared note","reaction":null,"page":12,"totalPagesSnapshot":300,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z","visibility":"club","notesRestricted":false,"profileRestricted":false}],"page":1,"limit":100,"hasNextPage":false}"""

    private fun roundsJson(): String =
        """{"rounds":[{"id":"round-1","clubId":"$CLUB_ID","clubBookId":"$CLUB_BOOK_ID","state":"active","startsAt":"2026-09-01T00:00:00Z","deadlineAt":"2026-10-01T00:00:00Z","durationDays":30,"readings":[{"id":"club-reading-1","clubMembershipId":"membership-1","clubBookId":"$CLUB_BOOK_ID","lifecycle":"active","trackedPages":${currentPage.get()}}]}],"page":1,"limit":100,"hasNextPage":false}"""

    private fun userBookJson(): String =
        """{"id":"$USER_BOOK_ID","origin":"personal","rating":null,"notes":[],"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z","book":${bookJson()}}"""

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
    )

    private companion object {
        val JSON_MEDIA_TYPE = "application/json".toMediaType()
    }
}
