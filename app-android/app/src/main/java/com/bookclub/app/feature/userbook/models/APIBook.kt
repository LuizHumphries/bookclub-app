package com.bookclub.app.feature.userbook.models

import com.bookclub.app.core.product.communitynotes.CommunityRating
import com.bookclub.app.feature.search.models.BookSearchItem
import kotlinx.serialization.Serializable

@Serializable
data class APIBook(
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
    val averageRating: BookSearchItem.Rating? = null,
    val ratingsCount: Int? = null,
    val isbn10: String? = null,
    val isbn13: String? = null,
    val communityRating: CommunityRating? = null,
) {
    val authorLine: String get() = authors.takeIf(List<String>::isNotEmpty)?.joinToString(", ") ?: publisher
    val publishedYear: String? get() = publishedDate?.takeIf { it.length >= 4 }?.take(4)
    /** Android's image loader accepts a string reference; iOS exposes the same URL as URL?. */
    val coverURL: String?
        get() = coverImageUrl?.takeIf(String::isNotBlank)
            ?.replaceFirst("http://", "https://")
}
