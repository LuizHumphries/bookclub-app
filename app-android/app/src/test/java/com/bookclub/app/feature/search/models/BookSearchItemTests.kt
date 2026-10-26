package com.bookclub.app.feature.search.models

import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.search.bookSourceAttributionKey
import com.bookclub.app.feature.search.bookSourceAttributionSources
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BookSearchItemTests {
    private fun book(source: String, externalId: String? = "x1") =
        BookSearchItem(source = BookSearchItem.Source.fromWire(source), externalId = externalId, title = "T")

    @Test
    fun sourceDecodesProvidersAndKeepsUnknownValues() {
        assertEquals(BookSearchItem.Source.GoogleBooks, book("google_books").source)
        assertEquals(BookSearchItem.Source.OpenLibrary, book("open_library").source)
        assertEquals(BookSearchItem.Source.Manual, book("manual").source)
        assertEquals(BookSearchItem.Source.Unknown("future"), book("future").source)
        assertEquals("future", book("future").source.rawValue)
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
            assertEquals(it, BookSearchItem.Source.fromWire(it).rawValue)
        }
        assertTrue(BookSearchItem.Source.isProvider("open_library"))
        assertFalse(BookSearchItem.Source.isProvider("manual"))
    }

    @Test
    fun attributionListHasOneLinePerProviderPresentInOrderOfFirstAppearance() {
        val items = listOf(book("open_library"), book("google_books"), book("open_library"), book("manual"))
        assertEquals(
            listOf(BookSearchItem.Source.OpenLibrary, BookSearchItem.Source.GoogleBooks),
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
        val google = requireNotNull(bookSourceAttributionKey(BookSearchItem.Source.GoogleBooks))
        val openLibrary = requireNotNull(bookSourceAttributionKey(BookSearchItem.Source.OpenLibrary))
        assertEquals("Dados: Google Books", copy.text(google, ProductLanguage.PortugueseBR))
        assertEquals("Data: Open Library", copy.text(openLibrary, ProductLanguage.EnglishUS))
        assertNull(bookSourceAttributionKey(BookSearchItem.Source.Manual))
        assertNull(bookSourceAttributionKey(BookSearchItem.Source.Unknown("future")))
    }
}
