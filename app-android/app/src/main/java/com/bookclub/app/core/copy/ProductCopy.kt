package com.bookclub.app.core.copy

import android.content.Context
import java.util.Locale
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

enum class ProductLanguage(val tag: String) {
    EnglishUS("en-US"),
    PortugueseBR("pt-BR");

    val displayName: String
        get() = when (this) {
            EnglishUS -> "English"
            PortugueseBR -> "Português"
        }

    companion object {
        fun fromLocale(locale: Locale): ProductLanguage =
            if (locale.country.equals("BR", ignoreCase = true)) PortugueseBR else EnglishUS
    }
}

@Serializable
private data class CopyCatalogDocument(
    val schemaVersion: Int,
    val sourceOfTruth: String,
    val generatedFrom: String,
    val languages: List<String>,
    val count: Int,
    val entries: List<CopyEntry>,
)

@Serializable
private data class CopyEntry(
    val key: String,
    val member: String,
    val variant: Int,
    val section: String,
    @SerialName("enUS") val englishUS: String,
    @SerialName("ptBR") val portugueseBR: String,
    val sourceLine: Int,
)

class ProductCopy private constructor(
    entries: List<CopyEntry>,
) {
    private val byKey = entries.associateBy(CopyEntry::key)

    fun text(
        member: String,
        language: ProductLanguage,
        variant: Int = 1,
        parameters: Map<String, String> = emptyMap(),
    ): String {
        val direct = byKey[member]
        val entry = direct ?: byKey["$member.$variant"]
            ?: error("BookclubCopy member '$member' variant $variant is missing")
        val template = when (language) {
            ProductLanguage.EnglishUS -> entry.englishUS
            ProductLanguage.PortugueseBR -> entry.portugueseBR
        }
        return replaceParameters(template, parameters)
    }

    fun has(member: String, variant: Int = 1): Boolean =
        byKey.containsKey(member) || byKey.containsKey("$member.$variant")

    private fun replaceParameters(template: String, parameters: Map<String, String>): String {
        if (parameters.isEmpty()) return template
        return parameters.entries.fold(template) { value, (name, replacement) ->
            value.replace("{$name}", replacement)
        }
    }

    companion object {
        private val json = Json {
            ignoreUnknownKeys = false
            explicitNulls = false
        }

        fun load(context: Context): ProductCopy {
            val document = context.assets.open("product/copy-catalog.json")
                .bufferedReader(Charsets.UTF_8)
                .use { reader -> json.decodeFromString<CopyCatalogDocument>(reader.readText()) }
            require(document.schemaVersion == 1) { "Unsupported copy catalog schema" }
            require(document.count == document.entries.size) { "Copy catalog count is stale" }
            require(document.sourceOfTruth.contains("BookclubCopy")) { "Copy catalog is not iOS-derived" }
            return ProductCopy(document.entries)
        }

        internal fun forTesting(entries: Map<String, Pair<String, String>>): ProductCopy =
            ProductCopy(
                entries.map { (key, value) ->
                    CopyEntry(
                        key = key,
                        member = key.substringBefore('.'),
                        variant = key.substringAfter('.', "1").toInt(),
                        section = "Test",
                        englishUS = value.first,
                        portugueseBR = value.second,
                        sourceLine = 0,
                    )
                }
            )
    }
}
