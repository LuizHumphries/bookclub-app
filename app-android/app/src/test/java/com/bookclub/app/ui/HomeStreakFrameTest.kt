package com.bookclub.app.ui

import com.bookclub.app.app.StreakUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.FlameTier
import com.bookclub.app.ui.theme.BookclubStreakAccent
import com.bookclub.app.ui.theme.BookclubStreakFrame
import java.io.File
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeStreakFrameTest {
    private val copy = ProductCopy.forTesting(
        mapOf(
            "streakSummary.1" to ("1 reading day" to "1 dia de leitura"),
            "streakSummary.2" to ("{days} reading days" to "{days} dias de leitura"),
            "streakSummary.3" to ("1 page" to "1 página"),
            "streakSummary.4" to ("{pages} pages" to "{pages} páginas"),
            "streakAccessibility.1" to ("1 day streak" to "1 dia seguido"),
            "streakAccessibility.2" to ("{days} day streak" to "{days} dias seguidos"),
            "streakTierBlaze" to ("Blaze" to "Fogueira"),
        ),
    )

    @Test
    fun tierMapsToFrameAccents() {
        assertNull(BookclubStreakFrame.style(FlameTier.None, false).gradientStart)
        assertNull(BookclubStreakFrame.style(FlameTier.None, false).topEnd)
        assertEquals(BookclubStreakAccent.EmberDrop, BookclubStreakFrame.style(FlameTier.Ember, false).topEnd?.accent)
        assertEquals(BookclubStreakAccent.Flame, BookclubStreakFrame.style(FlameTier.Flame, false).topEnd?.accent)
        val blaze = BookclubStreakFrame.style(FlameTier.Blaze, true)
        assertEquals(BookclubStreakAccent.Flame, blaze.topEnd?.accent)
        assertEquals(BookclubStreakAccent.LeafCurl, blaze.bottomStart?.accent)
        val inferno = BookclubStreakFrame.style(FlameTier.Inferno, false)
        assertEquals(BookclubStreakAccent.FlameInferno, inferno.topEnd?.accent)
        assertEquals(BookclubStreakAccent.FlameCluster, inferno.bottomStart?.accent)
        val legend = BookclubStreakFrame.style(FlameTier.Legend, false)
        assertEquals(BookclubStreakAccent.LaurelFlame, legend.topEnd?.accent)
        assertTrue(legend.cornerBrackets)
        assertNotNull(legend.gradientStart)
    }

    @Test
    fun errorStateUsesNeutralFrameAndNoCount() {
        val failed = StreakUiState(visibleMonth = LocalDate.of(2026, 10, 1), monthFailed = true)
        assertTrue(failed.showsCalendar)
        assertEquals(FlameTier.None, streakFrameTier(failed))
    }

    @Test
    fun summaryHandlesSingularAndPlural() {
        assertEquals("7 reading days · 126 pages", streakSummaryText(7, 126, copy, ProductLanguage.EnglishUS))
        assertEquals("1 reading day · 1 page", streakSummaryText(1, 1, copy, ProductLanguage.EnglishUS))
        assertEquals("7 dias de leitura · 126 páginas", streakSummaryText(7, 126, copy, ProductLanguage.PortugueseBR))
        assertEquals("1 dia de leitura · 1 página", streakSummaryText(1, 1, copy, ProductLanguage.PortugueseBR))
    }

    @Test
    fun headerLabelStatesDaysThenTier() {
        assertEquals("7 day streak, Blaze", streakHeaderLabel(7, FlameTier.Blaze, copy, ProductLanguage.EnglishUS))
        assertEquals("7 dias seguidos, Fogueira", streakHeaderLabel(7, FlameTier.Blaze, copy, ProductLanguage.PortugueseBR))
        assertEquals("1 day streak", streakHeaderLabel(1, FlameTier.None, copy, ProductLanguage.EnglishUS))
    }

    @Test
    fun generatedCatalogCarriesTheRedesignCopy() {
        val catalog = File("../../fixtures/product/copy-catalog.json").readText()
        listOf(
            "\"streakSummary.4\"", "\"streakLegendSome\"", "\"streakLegendMore\"", "\"streakLegendLots\"",
            "\"streakUnavailable\"", "\"streakHistoryUnavailableTitle\"", "\"streakHistoryUnavailableBody\"",
            "Reading history unavailable", "Your progress has not changed.",
        ).forEach { assertTrue(it, catalog.contains(it)) }
    }
}
