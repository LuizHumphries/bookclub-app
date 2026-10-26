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
    fun clubBookLimitExplanationCopyIsPresentAndBilingual() {
        val text = requireNotNull(
            javaClass.classLoader?.getResourceAsStream("product/copy-catalog.json")
        ).bufferedReader().use { it.readText() }
        val entries = Json.parseToJsonElement(text).jsonObject.getValue("entries").jsonArray
            .associateBy { it.jsonObject.getValue("key").jsonPrimitive.content }

        assertEquals(
            "Future-book capacity reached",
            entries.getValue("clubBookLimitTitle").jsonObject.getValue("enUS").jsonPrimitive.content,
        )
        assertEquals(
            "Limite de livros futuros atingido",
            entries.getValue("clubBookLimitTitle").jsonObject.getValue("ptBR").jsonPrimitive.content,
        )
        val noSlotBody = entries.getValue("clubBookLimitBody.1").jsonObject
        assertEquals(
            "The club has no available future-book slot right now.",
            noSlotBody.getValue("enUS").jsonPrimitive.content,
        )
        assertEquals(
            "O clube não tem vaga para outro livro futuro agora.",
            noSlotBody.getValue("ptBR").jsonPrimitive.content,
        )
        val apiLimitBody = entries.getValue("clubBookLimitBody.2").jsonObject
        assertTrue(apiLimitBody.getValue("enUS").jsonPrimitive.content.contains("{maxAvailableClubBooks}"))
        assertTrue(apiLimitBody.getValue("enUS").jsonPrimitive.content.contains("Finished books do not occupy"))
        assertTrue(apiLimitBody.getValue("ptBR").jsonPrimitive.content.contains("{maxAvailableClubBooks}"))
        assertTrue(apiLimitBody.getValue("ptBR").jsonPrimitive.content.contains("Livros concluídos não ocupam"))
        assertEquals(
            "Finish, archive or remove an available book to make room, then refresh.",
            entries.getValue("clubBookLimitTiming").jsonObject.getValue("enUS").jsonPrimitive.content,
        )
        assertEquals(
            "Conclua, arquive ou remova um livro disponível para abrir espaço e atualize.",
            entries.getValue("clubBookLimitTiming").jsonObject.getValue("ptBR").jsonPrimitive.content,
        )
        assertEquals(
            "This club is full. Archive a book before adding another.",
            entries.getValue("clubBookFull").jsonObject.getValue("enUS").jsonPrimitive.content,
        )
        assertEquals(
            "Este clube está cheio. Arquive um livro antes de adicionar outro.",
            entries.getValue("clubBookFull").jsonObject.getValue("ptBR").jsonPrimitive.content,
        )
    }
}
