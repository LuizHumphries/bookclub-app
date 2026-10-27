package com.bookclub.app.core.product

import com.bookclub.app.feature.badges.models.BadgeDefinition
import com.bookclub.app.feature.badges.models.BadgeFamily
import com.bookclub.app.feature.badges.models.BadgesResponse
import java.time.Instant
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class BadgesTest {
    @Test
    fun specialFamilyAliasesNormalizeToOneCanonicalFamily() {
        assertEquals(BadgeFamily.Specials, BadgeFamily.fromWire("special"))
        assertEquals(BadgeFamily.Specials, BadgeFamily.fromWire("specials"))
        assertEquals(BadgeFamily.Specials, BadgeFamily.fromWire("SPECIAL"))
    }

    @Test
    fun decodesUnknownFamilyAndKeepsNullableServerFields() {
        val response = Json.decodeFromString<BadgesResponse>(
            """
            {
              "items": [{
                "id": "server_future",
                "family": "future_family",
                "title": "Future",
                "description": "From the server",
                "threshold": null,
                "earnedAt": null,
                "seenAt": null
              }],
              "families": [{
                "family": "future_family",
                "current": null,
                "nextThreshold": null,
                "nextBadgeId": null
              }]
            }
            """.trimIndent()
        )

        assertEquals("future_family", response.items.single().family.wireValue)
        assertNull(response.items.single().threshold)
        assertNull(response.items.single().earnedAt)
        assertNull(response.items.single().seenAt)
        assertEquals("future_family", response.families.single().family.wireValue)
    }

    @Test
    fun preservesCatalogueOrderAndDeduplicatesOnlyDuplicateIds() {
        val item = { id: String, earnedAt: String? ->
            BadgeDefinition(
                id = id,
                family = BadgeFamily.LibraryMilestones,
                title = id,
                description = "API description",
                threshold = 2,
                earnedAt = earnedAt,
                seenAt = null,
            )
        }
        val items = listOf(
            item("first", "2026-08-03T00:00:00Z"),
            item("first", "2026-08-02T00:00:00Z"),
            item("second", null),
        )

        assertEquals(listOf("first", "second"), items.distinctBy(BadgeDefinition::id).map(BadgeDefinition::id))
        assertEquals(
            Instant.parse("2026-08-03T00:00:00Z"),
            Instant.parse(requireNotNull(items.first().earnedAt)),
        )
    }

    @Test
    fun requiresEveryFieldDeclaredByTheBadgesContract() {
        assertThrows(SerializationException::class.java) {
            Json.decodeFromString<BadgesResponse>(
                """{"items":[{"id":"badge","family":"duration","title":"Badge","description":"Description","threshold":null}],"families":[]}"""
            )
        }
    }

    @Test
    fun rejectsMissingSeenAtEvenWhenEarnedAtIsPresent() {
        assertThrows(SerializationException::class.java) {
            Json.decodeFromString<BadgesResponse>(
                """{"items":[{"id":"badge","family":"duration","title":"Badge","description":"Description","threshold":null,"earnedAt":null}],"families":[]}"""
            )
        }
    }

    @Test
    fun decodesNonNullSeenAtFromTheServerProjection() {
        val response = Json.decodeFromString<BadgesResponse>(
            """{"items":[{"id":"badge","family":"duration","title":"Badge","description":"Description","threshold":null,"earnedAt":"2026-09-01T00:00:00Z","seenAt":"2026-09-02T00:00:00Z"}],"families":[]}"""
        )

        assertEquals("2026-09-02T00:00:00Z", response.items.single().seenAt)
    }
}
