package com.bookclub.app.feature.readinggoal

import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.copy.plannedYearAction
import com.bookclub.app.core.copy.readingGoalBooksCount
import com.bookclub.app.core.copy.readingGoalPace
import com.bookclub.app.core.copy.readingGoalReached
import com.bookclub.app.core.copy.readingGoalSummary
import com.bookclub.app.feature.readinggoal.models.ReadingGoalPace
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ReadingGoalCopyTests {
    private val copy = loadFixtureCopy()

    @Test
    fun paceIsAPlainFactInBothLanguages() {
        assertEquals("3 ahead of pace", copy.readingGoalPace(3, 9.0, ProductLanguage.EnglishUS))
        assertEquals("3 à frente do ritmo", copy.readingGoalPace(3, 9.0, ProductLanguage.PortugueseBR))
        assertEquals("On pace", copy.readingGoalPace(0, 9.0, ProductLanguage.EnglishUS))
        assertEquals("No ritmo", copy.readingGoalPace(0, 9.0, ProductLanguage.PortugueseBR))
    }

    @Test
    fun belowPaceNeverUsesLossOrShameWords() {
        val sentence = copy.readingGoalPace(-4, 9.0, ProductLanguage.EnglishUS)
        assertEquals("Pace so far: 9 books", sentence)
        listOf("behind", "late", "miss", "fail", "lag").forEach { word ->
            assertFalse(sentence.lowercase().contains(word))
        }
        assertFalse(copy.readingGoalPace(-4, 9.0, ProductLanguage.PortugueseBR).lowercase().contains("atras"))
    }

    @Test
    fun reachedStateIsCalmAndSummaryDoesNotKeepPaceCopy() {
        assertEquals("Goal reached", copy.readingGoalReached(ProductLanguage.EnglishUS))
        assertEquals("Meta alcançada", copy.readingGoalReached(ProductLanguage.PortugueseBR))
        assertFalse(copy.readingGoalReached(ProductLanguage.EnglishUS).contains("!"))
        assertEquals(
            "12 of 24 books",
            copy.readingGoalSummary(
                12,
                24,
                ReadingGoalPace(9.4, 12, "2026-10-25"),
                reached = true,
                language = ProductLanguage.EnglishUS,
            ),
        )
        assertEquals("1 of 1 book", copy.readingGoalBooksCount(1, 1, ProductLanguage.EnglishUS))
        assertEquals("1 de 1 livro", copy.readingGoalBooksCount(1, 1, ProductLanguage.PortugueseBR))
    }

    @Test
    fun plannedYearCopyExistsInBothLanguages() {
        assertEquals("Read in…", copy.plannedYearAction(ProductLanguage.EnglishUS))
        assertEquals("Ler em…", copy.plannedYearAction(ProductLanguage.PortugueseBR))
    }

    private fun loadFixtureCopy(): ProductCopy {
        val text = requireNotNull(javaClass.classLoader?.getResourceAsStream("product/copy-catalog.json"))
            .bufferedReader().use { it.readText() }
        val entries = Json.parseToJsonElement(text).jsonObject.getValue("entries").jsonArray
        val copyEntries = entries.associate { element ->
            val entry = element.jsonObject
            entry.getValue("key").jsonPrimitive.content to (
                entry.getValue("enUS").jsonPrimitive.content to entry.getValue("ptBR").jsonPrimitive.content
                )
        }
        return ProductCopy.forTesting(copyEntries)
    }
}
