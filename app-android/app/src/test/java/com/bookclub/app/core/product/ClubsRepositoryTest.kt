package com.bookclub.app.core.product

import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.sharedreading.*
import com.bookclub.app.core.product.userbook.*
import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.feature.clubs.invitations.models.memberCount
import java.time.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import mockwebserver3.*
import org.junit.Assert.*
import org.junit.Test

class ClubsRepositoryTest : ProductRepositoryTestBase() {
    @Test
    fun createClubOmitsAbsentOptionalIdentityFieldsAndIncludesSharedReadingRules(): Unit = runBlocking {
        server.enqueue(
            MockResponse.Builder()
                .code(201)
                .body("""{"id":"club-1","name":"Readers"}""")
                .build()
        )

        repository.createClub(
            name = "Readers",
            description = null,
            image = null,
            readingMode = "shared_reading",
            sharedReadingDurationDays = 30,
            lateJoinPolicy = "join_current",
            allowsReadingImport = true,
            mutationId = "create-shared-1",
        )

        val body = Json.parseToJsonElement(requireNotNull(server.takeRequest().body).utf8()).jsonObject
        assertEquals(
            setOf(
                "name",
                "clientMutationId",
                "readingMode",
                "sharedReadingDurationDays",
                "lateJoinPolicy",
                "allowsReadingImport",
            ),
            body.keys,
        )
        assertEquals("create-shared-1", body["clientMutationId"]?.toString()?.trim('"'))
        assertEquals("shared_reading", body["readingMode"]?.toString()?.trim('"'))
        assertEquals(30, body["sharedReadingDurationDays"]?.toString()?.toInt())
        assertEquals("join_current", body["lateJoinPolicy"]?.toString()?.trim('"'))
        assertEquals("true", body["allowsReadingImport"]?.toString())
    }

    @Test
    fun createClubPreservesIdentityFieldsAndOmitsSharedOnlyRulesForFreeChoice(): Unit = runBlocking {
        server.enqueue(
            MockResponse.Builder()
                .code(201)
                .body("""{"id":"club-1","name":"Readers","description":"Books","image":"image-ref"}""")
                .build()
        )

        repository.createClub(
            name = "Readers",
            description = "Books",
            image = "image-ref",
            readingMode = "free_choice",
            sharedReadingDurationDays = 30,
            lateJoinPolicy = "join_current",
            allowsReadingImport = true,
            mutationId = "create-free-1",
        )

        val body = Json.parseToJsonElement(requireNotNull(server.takeRequest().body).utf8()).jsonObject
        assertEquals("Books", body["description"]?.toString()?.trim('"'))
        assertEquals("image-ref", body["image"]?.toString()?.trim('"'))
        assertFalse(body.containsKey("sharedReadingDurationDays"))
        assertFalse(body.containsKey("lateJoinPolicy"))
        assertEquals("true", body["allowsReadingImport"]?.toString())
    }

    @Test
    fun getClubHydratesManagedImageWithAuthenticatedOriginalDataUrl() = runBlocking {
        credentials.write(CredentialKey.SessionToken, "club-session")
        val reference = "/v1/clubs/club-1/image?v=2026-09-09T12%3A00%3A00Z"
        val original = "data:image/png;base64,AQIDBAUG"
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .body("""{"id":"club-1","name":"Readers","image":"$reference"}""")
                .build()
        )
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .body("""{"image":"$original"}""")
                .build()
        )

        val club = repository.getClub("club-1")

        assertEquals(original, club.image)
        val detailRequest = server.takeRequest()
        val imageRequest = server.takeRequest()
        assertEquals("Bearer club-session", detailRequest.headers["Authorization"])
        assertEquals("Bearer club-session", imageRequest.headers["Authorization"])
        assertEquals("/v1/clubs/club-1", detailRequest.url.encodedPath)
        assertEquals("/v1/clubs/club-1/image", imageRequest.url.encodedPath)
    }

    @Test
    fun managedImageFailureKeepsClubMetadataAndCompactReferenceForPlaceholder() = runBlocking {
        credentials.write(CredentialKey.SessionToken, "club-session")
        val reference = "/v1/clubs/club-1/image?v=revision-1"
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .body("""{"id":"club-1","name":"Readers","image":"$reference"}""")
                .build()
        )
        server.enqueue(MockResponse.Builder().code(503).body("{}" ).build())

        val club = repository.getClub("club-1")

        assertEquals("Readers", club.name)
        assertEquals(reference, club.image)
        assertEquals("Bearer club-session", server.takeRequest().headers["Authorization"])
        assertEquals("Bearer club-session", server.takeRequest().headers["Authorization"])
    }

    @Test
    fun managedImageCanResolveToExternalReferenceAfterServerRefresh() = runBlocking {
        credentials.write(CredentialKey.SessionToken, "club-session")
        val reference = "/v1/clubs/club-1/image?v=revision-1"
        val refreshed = "https://cdn.example.test/club-1.png"
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .body("""{"id":"club-1","name":"Readers","image":"$reference"}""")
                .build()
        )
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .body("""{"image":"$refreshed"}""")
                .build()
        )

        val club = repository.getClub("club-1")

        assertEquals(refreshed, club.image)
    }

    @Test
    fun listSummaryHydratesClubImageUsedByHome() = runBlocking {
        credentials.write(CredentialKey.SessionToken, "club-session")
        val reference = "/v1/clubs/club-1/image?v=revision-1"
        val original = "data:image/webp;base64,AAECAwQ="
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .body(
                    """[{"id":"club-1","name":"Readers","image":"$reference","summary":{"memberCount":1,"bookCount":0,"bookConnections":[],"viewerReading":null}}]"""
                )
                .build()
        )
        server.enqueue(MockResponse.Builder().code(200).body("""{"image":"$original"}""").build())

        val summary = repository.listClubSummaries().single()

        assertEquals(original, summary.club.image)
        assertEquals("/v1/clubs", server.takeRequest().url.encodedPath)
        assertEquals("/v1/clubs/club-1/image", server.takeRequest().url.encodedPath)
    }

    @Test
    fun restrictedClubSettingsOmitUntouchedIdentityFieldsButIncludeRules(): Unit = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"id":"club-1","name":"Restricted club","allowsReadingImport":true}"""
        ).build())

        repository.updateClub(
            id = "club-1",
            name = null,
            description = null,
            image = null,
            includeDescription = false,
            includeImage = false,
            allowsReadingImport = true,
            mutationId = "settings-1",
        )

        val request = server.takeRequest()
        val body = Json.parseToJsonElement(requireNotNull(request.body).utf8()).jsonObject
        assertEquals(
            setOf("allowsReadingImport", "clientMutationId"),
            body.keys,
        )
        assertEquals("true", body["allowsReadingImport"]?.toString())
        assertEquals("settings-1", body["clientMutationId"]?.toString()?.trim('"'))
    }

    @Test
    fun clubSettingsIncludeExplicitlyEditedIdentityFields(): Unit = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"id":"club-1","name":"New name","description":"New description","image":"new-image","allowsReadingImport":true}"""
        ).build())

        val updated = repository.updateClub(
            id = "club-1",
            name = "New name",
            description = "New description",
            image = "new-image",
            includeDescription = true,
            includeImage = true,
            allowsReadingImport = true,
            mutationId = "settings-2",
        )

        val request = server.takeRequest()
        val body = Json.parseToJsonElement(requireNotNull(request.body).utf8()).jsonObject
        assertEquals("New name", body["name"]?.toString()?.trim('"'))
        assertEquals("New description", body["description"]?.toString()?.trim('"'))
        assertEquals("new-image", body["image"]?.toString()?.trim('"'))
        assertEquals("settings-2", body["clientMutationId"]?.toString()?.trim('"'))
        assertEquals("New name", updated.name)
    }

    @Test
    fun aggregatesTwoPagesOfInvitations() = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"page":1,"limit":1,"hasNextPage":true,"invitations":[{"id":"inv-1","clubId":"club-1","createdAt":"2026-01-01T00:00:00Z","expiresAt":"2026-02-01T00:00:00Z"}]}"""
        ).build())
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"page":2,"limit":1,"hasNextPage":false,"invitations":[{"id":"inv-2","clubId":"club-1","createdAt":"2026-01-02T00:00:00Z","expiresAt":"2026-02-02T00:00:00Z"}]}"""
        ).build())

        val result = repository.listInvitations("club-1")

        assertEquals(listOf("inv-1", "inv-2"), result.map(ClubInvitation::id))
        val firstRequest = server.takeRequest()
        val secondRequest = server.takeRequest()
        assertEquals("/v1/clubs/club-1/invitations", firstRequest.url.encodedPath)
        assertEquals("page=1&limit=100", firstRequest.url.query)
        assertEquals("page=2&limit=100", secondRequest.url.query)
    }
}
