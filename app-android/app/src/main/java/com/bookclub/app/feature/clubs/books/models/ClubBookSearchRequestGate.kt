package com.bookclub.app.feature.clubs.books.models

import com.bookclub.app.feature.search.models.BookSearchItem
import java.time.Instant

class ClubBookSearchRequestGate(private val now: () -> Instant = Instant::now, private val lifetime: Double = 60.0) {
    sealed interface Decision {
        data class Start(val generation: Long) : Decision
        data class Cached(val results: List<BookSearchItem>) : Decision
        data object InFlight : Decision
    }
    private var generation = 0L
    private var inFlightQuery: String? = null
    private val cache = mutableMapOf<String, Pair<List<BookSearchItem>, Instant>>()
    fun begin(query: String): Decision {
        if (inFlightQuery == query) return Decision.InFlight
        generation++
        cache[query]?.let { (results, storedAt) ->
            if (java.time.Duration.between(storedAt, now()).toNanos() / 1e9 < lifetime) { inFlightQuery = null; return Decision.Cached(results) }
            cache.remove(query)
        }
        inFlightQuery = query; return Decision.Start(generation)
    }
    fun complete(query: String, generation: Long, results: List<BookSearchItem>): Boolean {
        if (this.generation != generation || inFlightQuery != query) return false
        cache[query] = results to now(); inFlightQuery = null; return true
    }
    fun fail(query: String, generation: Long): Boolean {
        if (this.generation != generation || inFlightQuery != query) return false
        inFlightQuery = null; return true
    }
    fun cancel() { generation++; inFlightQuery = null }
}
