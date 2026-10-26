package com.bookclub.app.ui

import com.bookclub.app.R
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.streak.streakDayDescription
import com.bookclub.app.feature.streak.streakMarkerDrawable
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
            "streakDayPagesAccessibility.1" to ("1 page read" to "1 página lida"),
            "streakDayPagesAccessibility.2" to ("{pages} pages read" to "{pages} páginas lidas"),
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
        assertEquals("Oct 7, 2026, today, 1 page read", streakDayDescription("Oct 7, 2026", true, 1, copy.bookclubCopy(ProductLanguage.EnglishUS), ProductLanguage.EnglishUS))
        assertEquals("Oct 6, 2026, 18 pages read", streakDayDescription("Oct 6, 2026", false, 18, copy.bookclubCopy(ProductLanguage.EnglishUS), ProductLanguage.EnglishUS))
        assertEquals("6 de out. de 2026, 1 página lida", streakDayDescription("6 de out. de 2026", false, 1, copy.bookclubCopy(ProductLanguage.PortugueseBR), ProductLanguage.PortugueseBR))
        assertEquals("6 de out. de 2026, 72 páginas lidas", streakDayDescription("6 de out. de 2026", false, 72, copy.bookclubCopy(ProductLanguage.PortugueseBR), ProductLanguage.PortugueseBR))
        assertEquals("Oct 5, 2026", streakDayDescription("Oct 5, 2026", false, 0, copy.bookclubCopy(ProductLanguage.EnglishUS), ProductLanguage.EnglishUS))
    }

    @Test
    fun generatedCatalogCarriesThePagesCopy() {
        val catalog = File("../../fixtures/product/copy-catalog.json").readText()
        assertTrue(catalog.contains("\"streakDayPagesAccessibility.1\""))
        assertTrue(catalog.contains("{pages} pages read"))
        assertTrue(catalog.contains("{pages} páginas lidas"))
    }
}
