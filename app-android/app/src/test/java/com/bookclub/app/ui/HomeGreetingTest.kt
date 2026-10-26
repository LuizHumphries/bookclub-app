package com.bookclub.app.ui

import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.userbook.models.APIBook
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.userbook.models.APIReadingRecord
import com.bookclub.app.feature.userbook.models.ReadingStatus
import com.bookclub.app.feature.userbook.models.APIUserBook
import com.bookclub.app.feature.home.homeGreetingText
import com.bookclub.app.feature.home.homeGreetingVariant
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeGreetingTest {
    @Test
    fun matchesIOSGreetingBoundaries() {
        assertEquals(3, homeGreetingVariant(0))
        assertEquals(3, homeGreetingVariant(4))
        assertEquals(1, homeGreetingVariant(5))
        assertEquals(1, homeGreetingVariant(11))
        assertEquals(2, homeGreetingVariant(12))
        assertEquals(2, homeGreetingVariant(17))
        assertEquals(3, homeGreetingVariant(18))
        assertEquals(3, homeGreetingVariant(23))
    }

    @Test
    fun resumesActiveReadingAndFallsBackForWantToRead() {
        val copy = ProductCopy.forTesting(
            mapOf(
                "homeGreetingResume" to ("Back to {title}?" to "Voltar para {title}?"),
                "homeGreeting.1" to ("Good morning" to "Bom dia"),
            )
        )
        val active = entry("A long book title", "reading")
        val wantToRead = entry("A book to start", null)

        assertEquals(
            "Back to A long book title?",
            homeGreetingText(copy.bookclubCopy(ProductLanguage.EnglishUS), listOf(active), 20),
        )
        assertEquals(
            "Voltar para A long book title?",
            homeGreetingText(copy.bookclubCopy(ProductLanguage.PortugueseBR), listOf(active), 20),
        )
        assertEquals(
            "Good morning",
            homeGreetingText(copy.bookclubCopy(ProductLanguage.EnglishUS), listOf(wantToRead), 8),
        )
        assertEquals(
            "Bom dia",
            homeGreetingText(copy.bookclubCopy(ProductLanguage.PortugueseBR), listOf(wantToRead), 8),
        )
    }

    private fun entry(title: String, status: String?): LibraryBook {
        val book = APIBook(id = title, title = title, pageCount = 100)
        val record = status?.let {
            APIReadingRecord(
                id = "record-$title",
                userBookId = title,
                status = ReadingStatus.fromWire(it),
                totalPagesSnapshot = 100,
                book = book,
            )
        }
        return LibraryBook(
            userBook = APIUserBook(id = title, book = book),
            record = record,
            history = emptyList(),
        )
    }
}
