package com.bookclub.app.feature.push.models

import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.core.product.clubs.ClubBook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PushPayloadTest {
    private val clubId = "123e4567-e89b-12d3-a456-426614174000"
    private val bookId = "123e4567-e89b-12d3-a456-426614174001"

    @Test
    fun parsesTheVersionedAllowlist() {
        assertEquals(
            PushPayload(1, "home", PushDestination.Home),
            PushPayload.parse(mapOf("schemaVersion" to "1", "type" to "home")),
        )
        assertEquals(
            PushPayload(1, "club", PushDestination.Club(clubId)),
            PushPayload.parse(
                mapOf("schemaVersion" to "1", "type" to "club", "clubId" to clubId)
            ),
        )
        assertEquals(
            PushDestination.ClubBook(clubId, bookId),
            PushPayload.parse(
                mapOf(
                    "schemaVersion" to "1",
                    "type" to "clubBook",
                    "clubId" to clubId,
                    "clubBookId" to bookId,
                )
            )?.destination,
        )
    }

    @Test
    fun rejectsUnknownFieldsVersionsAndMalformedIdentifiers() {
        assertNull(PushPayload.parse(mapOf("schemaVersion" to "2", "type" to "home")))
        assertNull(
            PushPayload.parse(
                mapOf("schemaVersion" to "1", "type" to "club", "clubId" to "not-a-uuid")
            )
        )
        assertNull(
            PushPayload.parse(
                mapOf("schemaVersion" to "1", "type" to "home", "redirect" to "https://evil.example")
            )
        )
    }

    @Test
    fun parsesCurrentBackendEnvelopesIntoStableDestinations() {
        assertEquals(
            PushPayload(1, "clubBook", PushDestination.ClubBook(clubId, bookId)),
            PushPayload.parse(
                mapOf(
                    "type" to "new_club_book",
                    "clubId" to clubId,
                    "clubBookId" to bookId,
                )
            ),
        )
        assertEquals(
            PushPayload(1, "home", PushDestination.Home),
            PushPayload.parse(
                mapOf(
                    "type" to "streak_at_risk",
                    "personalAtRisk" to "false",
                    "clubsAtRisk" to "2",
                    "localDate" to "2026-09-10",
                )
            ),
        )
    }

    @Test
    fun rejectsMalformedCurrentBackendEnvelopes() {
        val valid = mapOf(
            "type" to "streak_at_risk",
            "personalAtRisk" to "true",
            "clubsAtRisk" to "2",
            "localDate" to "2026-09-10",
        )
        listOf(
            valid + ("personalAtRisk" to "1"),
            valid + ("clubsAtRisk" to "2.5"),
            valid + ("clubsAtRisk" to ""),
            valid + ("localDate" to "2026-02-30"),
            valid + ("redirect" to "https://evil.example"),
            valid + ("localDate" to "2026-9-10"),
        ).forEach { data -> assertNull(PushPayload.parse(data)) }
    }

    @Test
    fun parsesBackgroundNotificationTapDataButRejectsUnknownCustomKeys() {
        assertEquals(
            PushDestination.Club(clubId),
            PushPayload.parseSystemTrayData(
                mapOf(
                    "google.message_id" to "firebase-owned-metadata",
                    "gcm.n.e" to "1",
                    "from" to "sender-id",
                    "schemaVersion" to "1",
                    "type" to "club",
                    "clubId" to clubId,
                )
            )?.destination,
        )
        assertNull(
            PushPayload.parseSystemTrayData(
                mapOf(
                    "schemaVersion" to "1",
                    "type" to "home",
                    "redirect" to "https://evil.example",
                )
            )
        )
    }
}
