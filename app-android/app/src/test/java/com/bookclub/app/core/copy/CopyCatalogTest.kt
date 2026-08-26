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
}
