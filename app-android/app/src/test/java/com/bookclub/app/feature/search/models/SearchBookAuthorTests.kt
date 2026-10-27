package com.bookclub.app.feature.search.models
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchBookAuthorTests {
    @Test
    fun `author drawer keeps structured author matches and drops loose search hits`() {
        val matching = BookSearchItem(authors = listOf("José Saramago"))
        val unrelated = BookSearchItem(authors = listOf("José Silva"))

        assertTrue(matching.matchesAuthor("Jose Saramago"))
        assertFalse(unrelated.matchesAuthor("Jose Saramago"))
    }
}
