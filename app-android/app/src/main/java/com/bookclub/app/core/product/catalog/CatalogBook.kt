package com.bookclub.app.core.product.catalog

import com.bookclub.app.core.product.communitynotes.CommunityRating
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

@Serializable
data class CatalogBook(
    val id: String = "",
    val source: String = "",
    val externalId: String? = null,
    val title: String = "",
    val subtitle: String? = null,
    val description: String? = null,
    val authors: List<String> = emptyList(),
    val pageCount: Int = 0,
    val publisher: String = "",
    val publishedDate: String? = null,
    val mainCategory: String? = null,
    val categories: List<String> = emptyList(),
    val coverImageUrl: String? = null,
    val language: String? = null,
    val averageRating: JsonElement? = null,
    val ratingsCount: Int? = null,
    val isbn10: String? = null,
    val isbn13: String? = null,
    val communityRating: CommunityRating? = null,
) {
    val authorLine: String get() = authors.takeIf(List<String>::isNotEmpty)?.joinToString(", ") ?: publisher
    val publishedYear: String? get() = publishedDate?.takeIf { it.length >= 4 }?.take(4)
    val normalizedCoverUrl: String? get() = coverImageUrl?.replaceFirst("http://", "https://")
    val averageRatingValue: Double?
        get() = when (val value = averageRating) {
            null, JsonNull -> null
            is JsonPrimitive -> value.doubleOrNull ?: value.content.toDoubleOrNull()
            else -> null
        }
}
