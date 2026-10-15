package com.bookclub.app.core.product.catalog

import android.text.Html
import com.bookclub.app.core.product.communitynotes.CommunityRating
import java.text.Normalizer
import java.util.Locale
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

@Serializable
data class SearchBook(
    @SerialName("id") val bookId: String? = null,
    val source: String = "",
    val externalId: String? = null,
    val title: String = "",
    val subtitle: String? = null,
    val authors: List<String> = emptyList(),
    val pageCount: Int? = null,
    val publisher: String = "",
    val coverImageUrl: String? = null,
    val averageRating: JsonElement? = null,
    val ratingsCount: Int? = null,
    val description: String? = null,
    val publishedDate: String? = null,
    val mainCategory: String? = null,
    val categories: List<String> = emptyList(),
    val language: String? = null,
    val isbn10: String? = null,
    val isbn13: String? = null,
    val communityRating: CommunityRating? = null,
    /** Absent reads as unknown, not stored: community notes are only offered when true. */
    val existsLocally: Boolean? = null,
) {
    val id: String get() = bookId ?: externalId ?: title
    val authorLine: String get() = authors.takeIf(List<String>::isNotEmpty)?.joinToString(", ") ?: publisher
    fun matchesAuthor(author: String): Boolean {
        val expected = normalizedAuthor(author)
        return expected.isNotEmpty() && authors.any { normalizedAuthor(it) == expected }
    }
    val isAddable: Boolean get() = source == "google_books" && !externalId.isNullOrBlank()
    val publishedYear: String? get() = publishedDate?.takeIf { it.length >= 4 }?.take(4)
    val normalizedCoverUrl: String? get() = coverImageUrl?.replaceFirst("http://", "https://")
    val averageRatingValue: Double?
        get() = when (val value = averageRating) {
            null, JsonNull -> null
            is JsonPrimitive -> value.doubleOrNull ?: value.content.toDoubleOrNull()
            else -> null
        }
    val isbnLine: String? get() = listOfNotNull(isbn13, isbn10).filter(String::isNotBlank).joinToString(" / ").ifBlank { null }
    val readableDescription: String?
        get() {
            val raw = description?.trim()?.takeIf(String::isNotEmpty) ?: return null
            val decoded = Html.fromHtml(raw, Html.FROM_HTML_MODE_LEGACY).toString()
            return decoded
                .replace('\u00A0', ' ')
                .lineSequence()
                .map { it.replace(Regex("[\\t ]+"), " ").trim() }
                .filter(String::isNotEmpty)
                .joinToString("\n\n")
                .ifBlank { null }
        }

    private fun normalizedAuthor(author: String): String = Normalizer
        .normalize(author, Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .lowercase(Locale.ROOT)
        .filter(Char::isLetterOrDigit)
}
