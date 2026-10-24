package com.bookclub.app.feature.search

import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.catalog.SearchBook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BookSourceTest {
    private fun book(source: String, externalId: String? = "x1") =
        SearchBook(source = source, externalId = externalId, title = "T")

    @Test
    fun sourceDecodesProvidersAndKeepsUnknownValues() {
        assertEquals(SearchBook.Source.GoogleBooks, book("google_books").bookSource)
        assertEquals(SearchBook.Source.OpenLibrary, book("open_library").bookSource)
        assertEquals(SearchBook.Source.Manual, book("manual").bookSource)
        assertEquals(SearchBook.Source.Unknown("future"), book("future").bookSource)
        assertEquals("future", book("future").bookSource.rawValue)
    }

    @Test
    fun onlyProviderRowsWithAnExternalIdAreAddable() {
        assertTrue(book("google_books").isAddable)
        assertTrue(book("open_library").isAddable)
        assertFalse(book("manual").isAddable)
        assertFalse(book("future").isAddable)
        assertFalse(book("open_library", externalId = null).isAddable)
    }

    @Test
    fun wireValuesRoundTripAndOnlyProvidersCount() {
        listOf("google_books", "open_library", "manual").forEach {
            assertEquals(it, SearchBook.Source.fromWire(it).rawValue)
        }
        assertTrue(SearchBook.Source.isProvider("open_library"))
        assertFalse(SearchBook.Source.isProvider("manual"))
    }

    @Test
    fun attributionListHasOneLinePerProviderPresentInOrderOfFirstAppearance() {
        val items = listOf(book("open_library"), book("google_books"), book("open_library"), book("manual"))
        assertEquals(
            listOf(SearchBook.Source.OpenLibrary, SearchBook.Source.GoogleBooks),
            bookSourceAttributionSources(items),
        )
    }

    @Test
    fun attributionCopyNamesTheProvider() {
        val copy = ProductCopy.forTesting(
            mapOf(
                "bookSourceAttributionGoogleBooks" to ("Data: Google Books" to "Dados: Google Books"),
                "bookSourceAttributionOpenLibrary" to ("Data: Open Library" to "Dados: Open Library"),
            ),
        )
        val google = requireNotNull(bookSourceAttributionKey(SearchBook.Source.GoogleBooks))
        val openLibrary = requireNotNull(bookSourceAttributionKey(SearchBook.Source.OpenLibrary))
        assertEquals("Dados: Google Books", copy.text(google, ProductLanguage.PortugueseBR))
        assertEquals("Data: Open Library", copy.text(openLibrary, ProductLanguage.EnglishUS))
        assertNull(bookSourceAttributionKey(SearchBook.Source.Manual))
        assertNull(bookSourceAttributionKey(SearchBook.Source.Unknown("future")))
    }
}
