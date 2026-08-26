package com.bookclub.app.core.push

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
