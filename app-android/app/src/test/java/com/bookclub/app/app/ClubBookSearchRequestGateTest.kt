package com.bookclub.app.app

import com.bookclub.app.feature.search.models.BookSearchItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClubBookSearchRequestGateTest {
    private val result = BookSearchItem(
        bookID = "book-1",
        source = BookSearchItem.Source.GoogleBooks,
        externalId = "external-1",
        title = "A book",
    )

    @Test
    fun repeatedQueryIsIgnoredInFlightAndServedFromCacheAfterSuccess() {
        val gate = ClubBookSearchRequestGate()

        assertEquals(ClubBookSearchRequestDecision.Start, gate.begin("a book"))
        assertEquals(ClubBookSearchRequestDecision.InFlight, gate.begin("a book"))
        assertTrue(gate.complete("a book", listOf(result)))

        assertEquals(
            ClubBookSearchRequestDecision.Cached(listOf(result)),
            gate.begin("a book"),
        )
    }

    @Test
    fun staleCompletionCannotPopulateCacheAfterAReplacementQuery() {
        val gate = ClubBookSearchRequestGate()

        assertEquals(ClubBookSearchRequestDecision.Start, gate.begin("old query"))
        assertEquals(ClubBookSearchRequestDecision.Start, gate.begin("new query"))
        assertFalse(gate.complete("old query", listOf(result)))
        assertTrue(gate.complete("new query", listOf(result)))

        assertEquals(
            ClubBookSearchRequestDecision.Cached(listOf(result)),
            gate.begin("new query"),
        )
    }

    @Test
    fun cachedResultsExpireAfterTheLifetime() {
        var now = 1_000L
        val gate = ClubBookSearchRequestGate(nowMillis = { now })

        assertEquals(ClubBookSearchRequestDecision.Start, gate.begin("a book"))
        assertTrue(gate.complete("a book", listOf(result)))

        now += ClubBookSearchRequestGate.CACHE_LIFETIME_MILLIS - 1
        assertEquals(ClubBookSearchRequestDecision.Cached(listOf(result)), gate.begin("a book"))

        now += 2
        assertEquals(ClubBookSearchRequestDecision.Start, gate.begin("a book"))
    }
}
