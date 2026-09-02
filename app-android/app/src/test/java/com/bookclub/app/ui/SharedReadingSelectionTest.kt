package com.bookclub.app.ui

import com.bookclub.app.core.product.CatalogBook
import com.bookclub.app.core.product.ClubBook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SharedReadingSelectionTest {
    @Test
    fun carouselLandsOnEveryPossibleWinner() {
        val books = (1..5).map { "book-$it" }
        books.forEach { winner ->
            val plan = requireNotNull(SharedReadingDrawPlan.create(books, winner))
            assertTrue(plan.landingIndex > books.size)
            assertEquals(winner, plan.bookIdAt(plan.landingIndex))
            assertEquals(winner, plan.winnerId)
            assertEquals(books[(books.indexOf(winner) + 1) % books.size], plan.bookIdAt(plan.landingIndex + 1))
        }
    }

    @Test
    fun emptyAndSingleBookDrawsNeverInventAnotherCandidate() {
        assertNull(SharedReadingDrawPlan.create(emptyList(), "missing"))
        assertNull(SharedReadingDrawPlan.create(listOf("only"), "missing"))
        val only = requireNotNull(SharedReadingDrawPlan.create(listOf("only"), "only"))
        assertEquals(0, only.landingIndex)
        assertEquals("only", only.winnerId)
    }

    @Test
    fun pollPreviewUsesTheExactStableContractShortlist() {
        val books = (1..5).map { book(it.toString()) }
        val archived = book("archived").copy(state = "archived")
        val candidates = sharedReadingPollCandidates(listOf(archived, books.first()) + books)
        assertEquals(books.take(4).map(ClubBook::id), candidates.map(ClubBook::id))
        assertTrue(sharedReadingPollCandidates(emptyList()).isEmpty())
        assertEquals(books.take(1), sharedReadingPollCandidates(books.take(1)))
    }

    private fun book(id: String) = ClubBook(
        id = id, clubId = "club", state = "available",
        book = CatalogBook(id = id, title = "A club book", authors = listOf("An author")),
    )
}
