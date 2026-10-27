package com.bookclub.app.feature.clubs.services

import com.bookclub.app.testsupport.MainDispatcherRule
import org.junit.Rule
import com.bookclub.app.core.network.*
import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.core.security.InMemoryCredentialStore
import com.bookclub.app.feature.clubs.models.ClubState
import com.bookclub.app.feature.clubs.services.contract.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/** The actual API client configuration is part of the required-nullable contract. */
class ClubServiceTests {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()
    private lateinit var server: MockWebServer
    private lateinit var service: ClubService
    @Before fun setUp() {
        server = MockWebServer(); server.start()
        val credentials = InMemoryCredentialStore().also { it.write(CredentialKey.SessionToken, "synthetic-session") }
        service = ClubService(ApiClient(server.url("/"), OkHttpClient(), credentials))
    }
    @After fun tearDown() = server.close()
    private fun enqueue(body: String, status: Int = 200) = server.enqueue(MockResponse.Builder().code(status).body(body).build())
    private fun response(): JsonObject = Json.parseToJsonElement("""{"id":"club-1","name":"Reading room","description":null,"state":"open","allowsReadingImport":true,"closedAt":null,"createdAt":"2026-01-01T00:00:00Z","updatedAt":"2026-01-01T00:00:00Z","viewerMembership":{"id":"member-1","role":"owner","state":"active","joinedAt":"2026-01-01T00:00:00Z","blockedAt":null,"createdAt":"2026-01-01T00:00:00Z","updatedAt":"2026-01-01T00:00:00Z"},"availableActions":["close_club"]}""").jsonObject

    @Test fun explicitNullsAreAcceptedAndOptionalFieldsStayAbsent(): Unit = runBlocking {
        enqueue(response().toString())
        val club = service.club("club-1")
        assertEquals(ClubState.Open, club.state)
        assertNull(club.description); assertNull(club.closedAt); assertNull(club.avatarPreset)
        assertNull(club.readingMode); assertNull(club.sharedReadingDurationDays)
        assertEquals("member-1", club.viewerMembership?.id)
        assertNull(club.viewerMembership?.blockedAt)
        assertEquals("/v1/clubs/club-1", server.takeRequest().url.encodedPath)
    }

    @Test fun requiredNullableKeysCannotBeInferredByTheApplicationJsonConfiguration(): Unit = runBlocking {
        val valid = response()
        val missingBlockedAt = JsonObject(valid + ("viewerMembership" to JsonObject(valid.getValue("viewerMembership").jsonObject - "blockedAt")))
        for ((name, body) in listOf("description" to JsonObject(valid - "description"), "closedAt" to JsonObject(valid - "closedAt"), "viewerMembership.blockedAt" to missingBlockedAt)) {
            enqueue(body.toString())
            val failure = runCatching { service.club("club-1") }.exceptionOrNull()
            assertTrue("Missing $name must reject the response", failure is ApiCallException && failure.failure is ApiFailure.UnexpectedBody)
            server.takeRequest()
        }
    }

    @Test fun createAloneMayOmitAvailableActionsAndItsRequestDoesNotInventOptionalRules(): Unit = runBlocking {
        enqueue(JsonObject(response() - "availableActions").toString(), 201)
        val club = service.createClub("Reading room", null)
        assertTrue(club.availableActions.isEmpty())
        val request = server.takeRequest()
        val sent = Json.parseToJsonElement(requireNotNull(request.body).utf8()).jsonObject
        assertEquals("free_choice", sent.getValue("readingMode").jsonPrimitive.content)
        assertFalse(sent.containsKey("description")); assertFalse(sent.containsKey("avatarPreset"))
        assertFalse(sent.containsKey("allowsReadingImport")); assertFalse(sent.containsKey("sharedReadingDurationDays")); assertFalse(sent.containsKey("lateJoinPolicy"))
        enqueue(JsonObject(response() - "availableActions").toString())
        assertTrue(runCatching { service.club("club-1") }.exceptionOrNull() is ApiCallException)
    }

    @Test fun maskedSettingsDistinguishOmissionFromExplicitRemoval(): Unit = runBlocking {
        enqueue(response().toString())
        service.updateClub("club-1", description = NullableUpdate.Omit, avatarPreset = NullableUpdate.Omit)
        val omitted = Json.parseToJsonElement(requireNotNull(server.takeRequest().body).utf8()).jsonObject
        assertFalse(omitted.containsKey("description")); assertFalse(omitted.containsKey("avatarPreset"))
        enqueue(response().toString())
        service.updateClub("club-2", description = NullableUpdate.Value(null), avatarPreset = NullableUpdate.Value(null))
        val removed = Json.parseToJsonElement(requireNotNull(server.takeRequest().body).utf8()).jsonObject
        assertEquals(JsonNull, removed["description"]); assertEquals(JsonNull, removed["avatarPreset"])
        assertFalse(removed.containsKey("includeDescription")); assertFalse(removed.containsKey("includeAvatarPreset"))
    }

    @Test fun aFreshRestrictionProjectionRetiresTheOtherEndpointIdentity(): Unit = runBlocking {
        enqueue("""[{"membershipId":"member-2","user":{"id":"reader-2","name":"Old public name","avatarPreset":"book-01"},"rating":4.0,"notes":["stale"],"trackedPages":30}]""")
        enqueue("""{"page":1,"hasNextPage":false,"items":[{"annotationId":"annotation-1","author":{"membershipId":"member-2","profile":{"userId":"reader-2","displayName":"withheld","avatarPreset":"book-02"}},"text":null,"createdAt":"2026-01-01T00:00:00Z","updatedAt":"2026-01-01T00:00:00Z","visibility":"club","notesRestricted":true,"profileRestricted":true,"kind":"review"}]}""")
        val shared = service.shared("club-1", "club-book-1").single()
        assertTrue(shared.user.isRestricted); assertNull(shared.user.name); assertNull(shared.user.avatarPreset)
        assertTrue(shared.notesRestricted); assertTrue(shared.notes.isEmpty())
        assertEquals("annotation-1", shared.annotations.single().id)
        server.takeRequest(); server.takeRequest()
    }

    @Test fun safetyReceiptsRequireClosedAtAndPreserveThePrivateTargetPayload(): Unit = runBlocking {
        val receipt = """{"reportId":"report-1","status":"submitted","submittedAt":"2026-01-01T00:00:00Z","closedAt":null,"expiresAt":"2026-02-01T00:00:00Z"}"""
        enqueue(receipt, 201)
        val returned = service.contractService.submitSafetyReport(SafetyReportTarget.CommunityNote("book-1", "opaque-note-1"), SafetyReportReason.Privacy, "  details  ", "intent-1")
        assertNull(returned.closedAt)
        val request = server.takeRequest()
        assertEquals("/v1/safety/reports", request.url.encodedPath)
        val sent = Json.parseToJsonElement(requireNotNull(request.body).utf8()).jsonObject
        assertEquals("privacy", sent.getValue("reason").jsonPrimitive.content)
        assertEquals("details", sent.getValue("explanation").jsonPrimitive.content)
        assertEquals("intent-1", sent.getValue("clientMutationId").jsonPrimitive.content)
        assertEquals(setOf("type", "bookId", "noteId"), sent.getValue("target").jsonObject.keys)
        val missingClosedAt = JsonObject(Json.parseToJsonElement(receipt).jsonObject - "closedAt").toString()
        enqueue(missingClosedAt)
        val failure = runCatching { service.contractService.safetyReport("report-1") }.exceptionOrNull()
        assertTrue(failure is ApiCallException && failure.failure is ApiFailure.UnexpectedBody)
        assertEquals("/v1/safety/reports/report-1", server.takeRequest().url.encodedPath)
    }
    @Test fun largePagesDecodeLosslesslyAcrossSummaryReadingSharedReviewAndLeaderboard(): Unit = runBlocking {
        val pages = 3_000_000_000L
        val book = """{"id":"book","title":"Long reading","pageCount":300}"""
        val summary = Json.parseToJsonElement("""{"memberCount":1,"bookCount":1,"bookConnections":[],"viewerReading":{"clubBookId":"club-book","book":$book,"trackedPages":$pages,"readerCount":1}}""")
        enqueue(JsonArray(listOf(JsonObject(response() + ("summary" to summary)))).toString())
        val reading = requireNotNull(service.listClubSummaries().single().reading)
        assertEquals(pages, reading.readerPage); assertEquals(300L, reading.targetPage)
        assertEquals(1.0, reading.fraction, 0.0)
        assertEquals("/v1/clubs", server.takeRequest().url.encodedPath)

        enqueue("""{"readings":[{"id":"reading","clubMembershipId":"member-1","clubBookId":"club-book","trackedPages":$pages}]}""")
        assertEquals(pages, service.readings("club-1").single().trackedPages)
        assertEquals("/v1/clubs/club-1/readings", server.takeRequest().url.encodedPath)

        enqueue("""[{"membershipId":"member-1","user":{"id":"reader","name":"Reader"},"rating":null,"trackedPages":$pages}]""")
        enqueue("""{"page":1,"hasNextPage":false,"items":[{"annotationId":"review","author":{"membershipId":"member-1"},"kind":"review","text":"Review","page":$pages,"totalPagesSnapshot":$pages,"createdAt":"2026-01-01T00:00:00Z","updatedAt":"2026-01-01T00:00:00Z","visibility":"club","notesRestricted":false,"profileRestricted":false}]}""")
        val shared = service.shared("club-1", "club-book").single()
        assertEquals(pages, shared.trackedPages)
        assertEquals(pages, shared.annotations.single().page)
        assertEquals(pages, shared.annotations.single().totalPagesSnapshot)
        server.takeRequest(); server.takeRequest()

        enqueue("""{"metric":"tracked_pages","entries":[{"rank":1,"membershipId":"member-1","user":{"id":"reader","name":"Reader"},"trackedPages":$pages,"activeDays":1,"currentStreak":1,"longestStreak":1,"completedBooks":0}]}""")
        assertEquals(pages, service.contractService.clubLeaderboard("club-1").entries.single().trackedPages)
        assertEquals("/v1/clubs/club-1/leaderboard", server.takeRequest().url.encodedPath)
    }

}
