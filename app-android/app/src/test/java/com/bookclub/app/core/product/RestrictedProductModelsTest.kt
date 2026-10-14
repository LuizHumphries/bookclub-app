package com.bookclub.app.core.product

import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.sharedreading.*
import com.bookclub.app.core.product.userbook.*
import java.time.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import mockwebserver3.*
import org.junit.Assert.*
import org.junit.Test

class RestrictedProductModelsTest : ProductRepositoryTestBase() {
    @Test
    fun restrictionFlagsDefaultToUnrestrictedAndRestoreVisibleValues(): Unit = runBlocking {
        val user = Json.decodeFromString<ClubUser>(
            """{"id":"member-1","name":"Reader","image":"image-ref"}"""
        )
        val club = Json.decodeFromString<Club>(
            """{"id":"club-1","name":"Readers","description":"Description","image":"image-ref"}"""
        )
        val shared = Json.decodeFromString<SharedClubBookEntry>(
            """{"membershipId":"membership-1","user":{"id":"member-1","name":"Reader","image":"image-ref"},"rating":4.5,"notes":["A note"],"trackedPages":120}"""
        )

        assertEquals(false, user.isRestricted)
        assertEquals("Reader", user.visibleName)
        assertEquals("image-ref", user.visibleImage)
        assertEquals(false, club.isRestricted)
        assertEquals("Readers", club.visibleName)
        assertEquals("Description", club.visibleDescription)
        assertEquals("image-ref", club.visibleImage)
        assertEquals(false, shared.notesRestricted)
        assertEquals(listOf("A note"), shared.visibleNotes)
    }

    @Test
    fun restrictionsHideIdentityAndNotesButPreserveRatingAndPages(): Unit = runBlocking {
        val user = Json.decodeFromString<ClubUser>(
            """{"id":"member-1","name":"Hidden","image":"stale-image","isRestricted":true}"""
        )
        val club = Json.decodeFromString<Club>(
            """{"id":"club-1","name":"Hidden club","description":"stale-description","image":"stale-image","isRestricted":true}"""
        )
        val shared = Json.decodeFromString<SharedClubBookEntry>(
            """{"membershipId":"membership-1","user":{"id":"member-1","name":"Hidden","image":"stale-image","isRestricted":true},"rating":4.5,"notes":["private note"],"trackedPages":120,"notesRestricted":true}"""
        )

        assertEquals(null, user.visibleName)
        assertEquals(null, user.visibleImage)
        assertEquals(null, club.visibleName)
        assertEquals(null, club.visibleDescription)
        assertEquals(null, club.visibleImage)
        assertEquals(4.5, requireNotNull(shared.rating), 0.0)
        assertEquals(120, shared.trackedPages)
        assertEquals(emptyList<String>(), shared.visibleNotes)
    }
}
