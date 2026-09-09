package com.bookclub.app.core.copy

import com.bookclub.app.core.network.ApiErrorCode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ApiErrorCopyTest {
    @Test
    fun everyContractApiErrorCodeHasBilingualLocalizedCopy() {
        val copy = loadFixtureCopy()
        val fallback = "fallback"

        ApiErrorCode.knownValues.forEach { code ->
            val english = copy.apiErrorMessage(code, ProductLanguage.EnglishUS, fallback)
            val portuguese = copy.apiErrorMessage(code, ProductLanguage.PortugueseBR, fallback)

            assertNotEquals(code, fallback, english)
            assertNotEquals(code, fallback, portuguese)
            assertNotEquals(code, copy.text("apiErrorUnknown", ProductLanguage.EnglishUS), english)
            assertNotEquals(code, copy.text("apiErrorUnknown", ProductLanguage.PortugueseBR), portuguese)
            assertFalse("English copy leaked $code", english.contains(code))
            assertFalse("Portuguese copy leaked $code", portuguese.contains(code))
            assertNotEquals(code, english, portuguese)
        }
    }

    @Test
    fun unknownAndMissingApiErrorCodesUseSafeLocalizedFallbacks() {
        val copy = loadFixtureCopy()
        val fallback = "fallback"

        assertEquals(fallback, copy.apiErrorMessage(null, ProductLanguage.EnglishUS, fallback))
        assertEquals(fallback, copy.apiErrorMessage(null, ProductLanguage.PortugueseBR, fallback))
        assertNotEquals(fallback, copy.apiErrorMessage("FUTURE_CODE", ProductLanguage.EnglishUS, fallback))
        assertNotEquals(fallback, copy.apiErrorMessage("FUTURE_CODE", ProductLanguage.PortugueseBR, fallback))
    }

    private fun loadFixtureCopy(): ProductCopy {
        val text = requireNotNull(
            javaClass.classLoader?.getResourceAsStream("product/copy-catalog.json")
        ).bufferedReader().use { it.readText() }
        val entries = Json.parseToJsonElement(text).jsonObject.getValue("entries").jsonArray
        val copyEntries = entries.associate { element ->
            val entry = element.jsonObject
            entry.getValue("key").jsonPrimitive.content to (
                entry.getValue("enUS").jsonPrimitive.content to
                    entry.getValue("ptBR").jsonPrimitive.content
                )
        }
        return ProductCopy.forTesting(copyEntries)
    }
}
