package com.bookclub.app.core.product

import com.bookclub.app.core.product.catalog.SearchBook
import com.bookclub.app.core.product.library.matches
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchBookAuthorTest {
    @Test
    fun `author drawer keeps structured author matches and drops loose search hits`() {
        val matching = SearchBook(authors = listOf("José Saramago"))
        val unrelated = SearchBook(authors = listOf("José Silva"))

        assertTrue(matching.matchesAuthor("Jose Saramago"))
        assertFalse(unrelated.matchesAuthor("Jose Saramago"))
    }
}
