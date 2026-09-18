package com.bookclub.app.core.copy

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CopyCatalogTest {
    @Test
    fun catalogIsIosDerivedCompleteAndBilingual() {
        val text = requireNotNull(
            javaClass.classLoader?.getResourceAsStream("product/copy-catalog.json")
        ).bufferedReader().use { it.readText() }
        val root = Json.parseToJsonElement(text).jsonObject
        val entries = root.getValue("entries").jsonArray

        assertTrue(root.getValue("sourceOfTruth").jsonPrimitive.content.contains("BookclubCopy"))
        assertEquals(root.getValue("count").jsonPrimitive.content.toInt(), entries.size)
        assertEquals(
            entries.size,
            entries.map { it.jsonObject.getValue("key").jsonPrimitive.content }.toSet().size,
        )
        entries.forEach { element ->
            val entry = element.jsonObject
            assertTrue(entry.getValue("enUS").jsonPrimitive.content.isNotEmpty())
            assertTrue(entry.getValue("ptBR").jsonPrimitive.content.isNotEmpty())
        }
    }

    @Test
    fun homeResumeGreetingIsPresentAndParameterizedInBothLanguages() {
        val text = requireNotNull(
            javaClass.classLoader?.getResourceAsStream("product/copy-catalog.json")
        ).bufferedReader().use { it.readText() }
        val entries = Json.parseToJsonElement(text).jsonObject.getValue("entries").jsonArray
            .associateBy { it.jsonObject.getValue("key").jsonPrimitive.content }
        val entry = entries.getValue("homeGreetingResume").jsonObject

        assertEquals("Back to {title}?", entry.getValue("enUS").jsonPrimitive.content)
        assertEquals("Voltar para {title}?", entry.getValue("ptBR").jsonPrimitive.content)
    }

    @Test
    fun clubLimitSheetCopyIsPresentInBothLanguages() {
        val text = requireNotNull(
            javaClass.classLoader?.getResourceAsStream("product/copy-catalog.json")
        ).bufferedReader().use { it.readText() }
        val entries = Json.parseToJsonElement(text).jsonObject.getValue("entries").jsonArray
            .associateBy { it.jsonObject.getValue("key").jsonPrimitive.content }

        assertEquals(
            "Two clubs, for now",
            entries.getValue("clubLimitSheetTitle").jsonObject.getValue("enUS").jsonPrimitive.content,
        )
        assertEquals(
            "Dois clubes, por enquanto",
            entries.getValue("clubLimitSheetTitle").jsonObject.getValue("ptBR").jsonPrimitive.content,
        )
        listOf("clubLimitSheetBody", "clubLimitSheetTiming", "clubLimitSheetCTA", "clubLimitSheetTag")
            .forEach { key ->
                assertTrue(entries.containsKey(key))
                assertTrue(entries.getValue(key).jsonObject.getValue("enUS").jsonPrimitive.content.isNotEmpty())
                assertTrue(entries.getValue(key).jsonObject.getValue("ptBR").jsonPrimitive.content.isNotEmpty())
            }
    }

    @Test
    fun clubBookLimitExplanationCopyIsPresentAndBilingual() {
        val text = requireNotNull(
            javaClass.classLoader?.getResourceAsStream("product/copy-catalog.json")
        ).bufferedReader().use { it.readText() }
        val entries = Json.parseToJsonElement(text).jsonObject.getValue("entries").jsonArray
            .associateBy { it.jsonObject.getValue("key").jsonPrimitive.content }

        assertEquals(
            "More books, soon",
            entries.getValue("clubBookLimitTitle").jsonObject.getValue("enUS").jsonPrimitive.content,
        )
        assertEquals(
            "Mais livros, em breve",
            entries.getValue("clubBookLimitTitle").jsonObject.getValue("ptBR").jsonPrimitive.content,
        )
        assertTrue(entries.getValue("clubBookLimitBody").jsonObject.getValue("enUS").jsonPrimitive.content.contains("up to 4"))
        assertTrue(entries.getValue("clubBookLimitBody").jsonObject.getValue("enUS").jsonPrimitive.content.contains("already finished"))
        assertTrue(entries.getValue("clubBookLimitBody").jsonObject.getValue("ptBR").jsonPrimitive.content.contains("4 livros"))
        assertTrue(entries.getValue("clubBookLimitBody").jsonObject.getValue("ptBR").jsonPrimitive.content.contains("já terminou"))
        assertTrue(entries.getValue("clubBookLimitTiming").jsonObject.getValue("enUS").jsonPrimitive.content.contains("Finish the current reading"))
        assertTrue(entries.getValue("clubBookLimitTiming").jsonObject.getValue("ptBR").jsonPrimitive.content.contains("Termine a leitura atual"))
        assertEquals(
            "This club is full. Archive a book before adding another.",
            entries.getValue("clubBookFull").jsonObject.getValue("enUS").jsonPrimitive.content,
        )
        assertEquals(
            "Este clube está cheio. Arquive um livro antes de adicionar outro.",
            entries.getValue("clubBookFull").jsonObject.getValue("ptBR").jsonPrimitive.content,
        )
    }

    @Test
    fun clubReadCategoryAndCompletedStateCopyStayDistinct() {
        val text = requireNotNull(
            javaClass.classLoader?.getResourceAsStream("product/copy-catalog.json")
        ).bufferedReader().use { it.readText() }
        val entries = Json.parseToJsonElement(text).jsonObject.getValue("entries").jsonArray
            .associateBy { it.jsonObject.getValue("key").jsonPrimitive.content }

        assertEquals(
            "Read",
            entries.getValue("clubPastReadsTitle").jsonObject.getValue("enUS").jsonPrimitive.content,
        )
        assertEquals(
            "Lidos",
            entries.getValue("clubPastReadsTitle").jsonObject.getValue("ptBR").jsonPrimitive.content,
        )
        assertEquals(
            "Finished",
            entries.getValue("clubReadingFinished").jsonObject.getValue("enUS").jsonPrimitive.content,
        )
        assertEquals(
            "Concluído",
            entries.getValue("clubReadingFinished").jsonObject.getValue("ptBR").jsonPrimitive.content,
        )
    }

    @Test
    fun sharedReadingCompletionCopyIsPresentInBothLanguages() {
        val text = requireNotNull(
            javaClass.classLoader?.getResourceAsStream("product/copy-catalog.json")
        ).bufferedReader().use { it.readText() }
        val entries = Json.parseToJsonElement(text).jsonObject.getValue("entries").jsonArray
            .associateBy { it.jsonObject.getValue("key").jsonPrimitive.content }

        assertEquals(
            "You finished together",
            entries.getValue("sharedReadingCompletionTitle").jsonObject.getValue("enUS").jsonPrimitive.content,
        )
        assertEquals(
            "Vocês concluíram juntos",
            entries.getValue("sharedReadingCompletionTitle").jsonObject.getValue("ptBR").jsonPrimitive.content,
        )
        listOf("sharedReadingCompletionTitle", "sharedReadingCompletionDone").forEach { key ->
            assertTrue(entries.containsKey(key))
            assertTrue(entries.getValue(key).jsonObject.getValue("enUS").jsonPrimitive.content.isNotEmpty())
            assertTrue(entries.getValue(key).jsonObject.getValue("ptBR").jsonPrimitive.content.isNotEmpty())
        }
    }

    @Test
    fun personalNotePrivacyCopyUsesThreeModes() {
        val text = requireNotNull(
            javaClass.classLoader?.getResourceAsStream("product/copy-catalog.json")
        ).bufferedReader().use { it.readText() }
        val entries = Json.parseToJsonElement(text).jsonObject.getValue("entries").jsonArray
            .associateBy { it.jsonObject.getValue("key").jsonPrimitive.content }

        assertEquals(
            "All clubs",
            entries.getValue("bookNoteAudienceAllClubs").jsonObject.getValue("enUS").jsonPrimitive.content,
        )
        assertEquals(
            "Everything private",
            entries.getValue("bookNoteAudiencePrivate").jsonObject.getValue("enUS").jsonPrimitive.content,
        )
        assertEquals(
            "Per club",
            entries.getValue("bookNoteAudiencePerClub").jsonObject.getValue("enUS").jsonPrimitive.content,
        )
        assertTrue("bookNoteAudienceSelectedClubs" !in entries)
        listOf("bookNotePrivacySaved", "bookNotePrivacySaveFailed").forEach { key ->
            assertTrue(entries.containsKey(key))
            assertTrue(entries.getValue(key).jsonObject.getValue("ptBR").jsonPrimitive.content.isNotEmpty())
        }
    }
}
