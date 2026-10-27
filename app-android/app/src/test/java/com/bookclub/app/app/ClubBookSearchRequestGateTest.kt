package com.bookclub.app.app

import com.bookclub.app.feature.search.models.BookSearchItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import com.bookclub.app.feature.clubs.books.models.ClubBookSearchRequestGate
import com.bookclub.app.feature.clubs.books.models.ClubBookSearchRequestGate.Decision
import java.time.Instant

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

        val started = gate.begin("a book") as Decision.Start
        assertEquals(Decision.InFlight, gate.begin("a book"))
        assertTrue(gate.complete("a book", started.generation, listOf(result)))

        assertEquals(
            Decision.Cached(listOf(result)),
            gate.begin("a book"),
        )
    }

    @Test
    fun staleCompletionCannotPopulateCacheAfterAReplacementQuery() {
        val gate = ClubBookSearchRequestGate()

        val old = gate.begin("old query") as Decision.Start
        val fresh = gate.begin("new query") as Decision.Start
        assertFalse(gate.complete("old query", old.generation, listOf(result)))
        assertTrue(gate.complete("new query", fresh.generation, listOf(result)))

        assertEquals(
            Decision.Cached(listOf(result)),
            gate.begin("new query"),
        )
    }

    @Test
    fun cachedResultsExpireAfterTheLifetime() {
        var now = 1_000L
        val gate = ClubBookSearchRequestGate(now = { Instant.ofEpochMilli(now) })

        val started = gate.begin("a book") as Decision.Start
        assertTrue(gate.complete("a book", started.generation, listOf(result)))

        now += 60_000L - 1
        assertEquals(Decision.Cached(listOf(result)), gate.begin("a book"))

        now += 2
        assertTrue(gate.begin("a book") is Decision.Start)
    }
}
