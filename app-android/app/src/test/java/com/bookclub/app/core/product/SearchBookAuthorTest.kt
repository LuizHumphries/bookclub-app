package com.bookclub.app.core.product

import com.bookclub.app.feature.search.models.BookSearchItem
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchBookAuthorTest {
    @Test
    fun `author drawer keeps structured author matches and drops loose search hits`() {
        val matching = BookSearchItem(authors = listOf("José Saramago"))
        val unrelated = BookSearchItem(authors = listOf("José Silva"))

        assertTrue(matching.matchesAuthor("Jose Saramago"))
        assertFalse(unrelated.matchesAuthor("Jose Saramago"))
    }
}
