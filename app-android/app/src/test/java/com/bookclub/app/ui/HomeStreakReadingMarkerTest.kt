package com.bookclub.app.ui

import com.bookclub.app.R
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.theme.BookclubReadingVolumeMarker
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeStreakReadingMarkerTest {
    private val copy = ProductCopy.forTesting(
        mapOf(
            "streakToday" to ("today" to "hoje"),
            "streakDayPagesAccessibility.1" to ("read 1 page" to "leu 1 página"),
            "streakDayPagesAccessibility.2" to ("read {pages} pages" to "leu {pages} páginas"),
        ),
    )

    @Test
    fun pagesMapToMarkerLevelsAtEveryBoundary() {
        assertNull(BookclubReadingVolumeMarker.forPages(0))
        assertNull(BookclubReadingVolumeMarker.forPages(-3))
        assertEquals(BookclubReadingVolumeMarker.Some, BookclubReadingVolumeMarker.forPages(1))
        assertEquals(BookclubReadingVolumeMarker.Some, BookclubReadingVolumeMarker.forPages(20))
        assertEquals(BookclubReadingVolumeMarker.Few, BookclubReadingVolumeMarker.forPages(21))
        assertEquals(BookclubReadingVolumeMarker.Few, BookclubReadingVolumeMarker.forPages(50))
        assertEquals(BookclubReadingVolumeMarker.Lots, BookclubReadingVolumeMarker.forPages(51))
        assertEquals(BookclubReadingVolumeMarker.Lots, BookclubReadingVolumeMarker.forPages(900))
    }

    @Test
    fun everyLevelHasADistinctLightAndDarkDrawable() {
        val all = BookclubReadingVolumeMarker.entries.flatMap {
            listOf(streakMarkerDrawable(it, false), streakMarkerDrawable(it, true))
        }
        assertEquals(6, all.toSet().size)
        assertEquals(R.drawable.ic_reading_book_few_dark, streakMarkerDrawable(BookclubReadingVolumeMarker.Few, true))
        assertNotEquals(0, all.min())
    }

    @Test
    fun dayLabelStatesExactPagesWithSingularAndPlural() {
        assertEquals("Oct 7, 2026, today, read 1 page", streakDayDescription("Oct 7, 2026", true, 1, copy, ProductLanguage.EnglishUS))
        assertEquals("Oct 6, 2026, read 18 pages", streakDayDescription("Oct 6, 2026", false, 18, copy, ProductLanguage.EnglishUS))
        assertEquals("6 de out. de 2026, leu 1 página", streakDayDescription("6 de out. de 2026", false, 1, copy, ProductLanguage.PortugueseBR))
        assertEquals("6 de out. de 2026, leu 72 páginas", streakDayDescription("6 de out. de 2026", false, 72, copy, ProductLanguage.PortugueseBR))
        assertEquals("Oct 5, 2026", streakDayDescription("Oct 5, 2026", false, 0, copy, ProductLanguage.EnglishUS))
    }

    @Test
    fun generatedCatalogCarriesThePagesCopy() {
        val catalog = File("../../fixtures/product/copy-catalog.json").readText()
        assertTrue(catalog.contains("\"streakDayPagesAccessibility.1\""))
        assertTrue(catalog.contains("read {pages} pages"))
        assertTrue(catalog.contains("leu {pages} páginas"))
    }
}
