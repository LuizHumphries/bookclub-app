package com.bookclub.app.ui

import org.junit.Assert.assertFalse
import com.bookclub.app.ui.theme.BookclubReadingVolumeMarker
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.streak.models.FlameTier
import com.bookclub.app.ui.theme.BookclubStreakAccent
import com.bookclub.app.ui.theme.BookclubStreakFrame
import java.io.File
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import com.bookclub.app.feature.streak.streakHeaderLabel
import com.bookclub.app.feature.streak.streakLegendSpoken
import com.bookclub.app.feature.streak.streakSummaryText
import com.bookclub.app.feature.streak.streakTierName
import com.bookclub.app.feature.streak.streakVolumeDetail

class HomeStreakFrameTest {
    private val copy = ProductCopy.forTesting(
        mapOf(
            "streakMonthSummary.1" to ("1 reading day" to "1 dia de leitura"),
            "streakMonthSummary.2" to ("{readingDays} reading days" to "{readingDays} dias de leitura"),
            "streakMonthSummary.3" to ("1 page" to "1 página"),
            "streakMonthSummary.4" to ("{pages} pages" to "{pages} páginas"),
            "streakAccessibility.1" to ("1 day streak" to "1 dia seguido"),
            "streakAccessibility.2" to ("{days} day streak" to "{days} dias seguidos"),
            "flameTierName.1" to ("None" to "Nenhuma"),
            "flameTierName.4" to ("Blaze" to "Fogueira"),
            "readingVolumeLabel.1" to ("Some" to "Pouco"),
            "readingVolumeLabel.3" to ("Lots" to "Muito"),
            "readingVolumeRange.1" to ("{lower}–{upper}" to "{lower}–{upper}"),
            "readingVolumeRange.2" to ("{lower}–{upper}" to "{lower}–{upper}"),
            "readingVolumeRange.3" to ("{lower}+" to "{lower}+"),
            "readingVolumeDetail.1" to ("{lower}–{upper} pages" to "{lower}–{upper} páginas"),
            "readingVolumeDetail.2" to ("{lower}–{upper} pages" to "{lower}–{upper} páginas"),
            "readingVolumeDetail.3" to ("{lower}+ pages" to "{lower}+ páginas"),
            "readingVolumeAccessibility.1" to ("{lower} to {upper} pages" to "de {lower} a {upper} páginas"),
            "readingVolumeAccessibility.3" to ("{lower} or more pages" to "{lower} páginas ou mais"),
        ),
    )

    @Test
    fun tierMapsToFrameAccents() {
        val none = BookclubStreakFrame.style(FlameTier.None, false)
        assertNull(none.gradientStart)
        assertNull(none.topTrailing)
        assertEquals(BookclubStreakAccent.Drop, BookclubStreakFrame.style(FlameTier.Ember, false).topTrailing)
        assertEquals(BookclubStreakAccent.Flame, BookclubStreakFrame.style(FlameTier.Flame, false).topTrailing)
        val blaze = BookclubStreakFrame.style(FlameTier.Blaze, true)
        assertEquals(BookclubStreakAccent.Flame, blaze.topTrailing)
        assertEquals(BookclubStreakAccent.Curl, blaze.bottomLeading)
        val inferno = BookclubStreakFrame.style(FlameTier.Inferno, false)
        assertEquals(BookclubStreakAccent.FlameLarge, inferno.topTrailing)
        assertEquals(BookclubStreakAccent.Cluster, inferno.bottomLeading)
        val legend = BookclubStreakFrame.style(FlameTier.Legend, false)
        assertEquals(BookclubStreakAccent.LaurelFlame, legend.topTrailing)
        assertTrue(legend.hasCornerBrackets)
        assertNotNull(legend.gradientStart)
    }

    @Test
    fun frameGeometryMatchesTheSharedTokens() {
        assertEquals(2f, BookclubStreakFrame.borderWidth.value)
        assertEquals(-6f, BookclubStreakFrame.accentOffset.value)
        val sizes = mapOf(
            BookclubStreakAccent.Drop to 20f, BookclubStreakAccent.Flame to 26f, BookclubStreakAccent.FlameLarge to 32f,
            BookclubStreakAccent.Curl to 24f, BookclubStreakAccent.Cluster to 32f,
            BookclubStreakAccent.LaurelFlame to 40f, BookclubStreakAccent.CornerBracket to 28f,
        )
        sizes.forEach { (accent, size) -> assertEquals(accent.name, size, accent.size.value) }
    }

    @Test
    fun summaryHandlesSingularAndPlural() {
        assertEquals("7 reading days · 126 pages", streakSummaryText(7, 126, copy.bookclubCopy(ProductLanguage.EnglishUS), ProductLanguage.EnglishUS))
        assertEquals("1 reading day · 1 page", streakSummaryText(1, 1, copy.bookclubCopy(ProductLanguage.EnglishUS), ProductLanguage.EnglishUS))
        assertEquals("7 dias de leitura · 126 páginas", streakSummaryText(7, 126, copy.bookclubCopy(ProductLanguage.PortugueseBR), ProductLanguage.PortugueseBR))
        assertEquals("1 dia de leitura · 1 página", streakSummaryText(1, 1, copy.bookclubCopy(ProductLanguage.PortugueseBR), ProductLanguage.PortugueseBR))
    }

    @Test
    fun headerLabelStatesDaysOnly() {
        assertEquals("7 day streak", streakHeaderLabel(7, FlameTier.Blaze, copy.bookclubCopy(ProductLanguage.EnglishUS), ProductLanguage.EnglishUS))
        assertEquals("7 dias seguidos", streakHeaderLabel(7, FlameTier.Blaze, copy.bookclubCopy(ProductLanguage.PortugueseBR), ProductLanguage.PortugueseBR))
        assertEquals("1 day streak", streakHeaderLabel(1, FlameTier.None, copy.bookclubCopy(ProductLanguage.EnglishUS), ProductLanguage.EnglishUS))
    }

    @Test
    fun noneTierKeepsItsLocalizedLabel() {
        assertEquals("None", streakTierName(FlameTier.None, copy.bookclubCopy(ProductLanguage.EnglishUS), ProductLanguage.EnglishUS))
        assertEquals("Nenhuma", streakTierName(FlameTier.None, copy.bookclubCopy(ProductLanguage.PortugueseBR), ProductLanguage.PortugueseBR))
    }

    @Test
    fun infoSheetRangesComeFromTokensAndCatalog() {
        val en = ProductLanguage.EnglishUS
        assertEquals("1–20 pages", streakVolumeDetail(BookclubReadingVolumeMarker.Some, copy.bookclubCopy(en), en))
        assertEquals("21–50 pages", streakVolumeDetail(BookclubReadingVolumeMarker.Few, copy.bookclubCopy(en), en))
        assertEquals("51+ pages", streakVolumeDetail(BookclubReadingVolumeMarker.Lots, copy.bookclubCopy(en), en))
        assertEquals("1–20 páginas", streakVolumeDetail(BookclubReadingVolumeMarker.Some, copy.bookclubCopy(ProductLanguage.PortugueseBR), ProductLanguage.PortugueseBR))
        assertEquals("Lots, 51 or more pages", streakLegendSpoken(BookclubReadingVolumeMarker.Lots, copy.bookclubCopy(en), en))
        assertEquals("Pouco, de 1 a 20 páginas", streakLegendSpoken(BookclubReadingVolumeMarker.Some, copy.bookclubCopy(ProductLanguage.PortugueseBR), ProductLanguage.PortugueseBR))
    }

    @Test
    fun generatedCatalogCarriesTheRedesignCopy() {
        val catalog = File("../../fixtures/product/copy-catalog.json").readText()
        listOf(
            "\"streakMonthSummary.4\"", "\"flameTierName.6\"", "\"readingVolumeLabel.3\"", "\"readingVolumeDetail.3\"", "\"streakInfoLabel\"", "\"streakInfoTitle\"", "\"streakInfoIntro\"",
            "\"streakUnavailable\"", "\"streakHistoryUnavailableTitle\"", "\"streakHistoryUnavailableBody\"",
            "Reading history unavailable", "Your progress has not changed.",
        ).forEach { assertTrue(it, catalog.contains(it)) }
    }
}
