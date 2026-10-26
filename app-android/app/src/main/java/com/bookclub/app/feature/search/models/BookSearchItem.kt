package com.bookclub.app.feature.search.models

import android.text.Html
import com.bookclub.app.core.product.catalog.CatalogBook
import com.bookclub.app.core.product.communitynotes.CommunityRating
import java.net.URI
import java.text.Normalizer
import java.util.Locale
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

/** One row of GET /v1/books/search, with provider/local identity and rating decoded as iOS expects. */
@Serializable
data class BookSearchItem(
    @SerialName("id") val bookID: String? = null,
    val source: Source = Source.Unknown(""),
    val externalId: String? = null,
    val title: String = "",
    val subtitle: String? = null,
    val authors: List<String> = emptyList(),
    val pageCount: Int? = null,
    val publisher: String = "",
    val coverImageUrl: String? = null,
    val averageRating: Rating? = null,
    val ratingsCount: Int? = null,
    val description: String? = null,
    val publishedDate: String? = null,
    val mainCategory: String? = null,
    val categories: List<String> = emptyList(),
    val language: String? = null,
    val isbn10: String? = null,
    val isbn13: String? = null,
    var communityRating: CommunityRating? = null,
    val existsLocally: Boolean? = null,
) {
    @Serializable(with = SourceSerializer::class)
    sealed class Source(val rawValue: String) {
        data object GoogleBooks : Source("google_books")
        data object OpenLibrary : Source("open_library")
        data object Manual : Source("manual")
        data class Unknown(val value: String) : Source(value)

        val isProvider: Boolean get() = this is GoogleBooks || this is OpenLibrary

        companion object {
            fun fromWire(wireValue: String): Source = when (wireValue) {
                "google_books" -> GoogleBooks
                "open_library" -> OpenLibrary
                "manual" -> Manual
                else -> Unknown(wireValue)
            }

            fun isProvider(wireValue: String): Boolean = fromWire(wireValue).isProvider
        }
    }

    @Serializable(with = RatingSerializer::class)
    data class Rating(val value: Double)

    val id: String get() = bookID ?: externalId ?: title
    val readableDescription: String?
        get() {
            val raw = description?.trim()?.takeIf(String::isNotEmpty) ?: return null
            return Html.fromHtml(raw, Html.FROM_HTML_MODE_LEGACY).toString()
                .replace('\u00A0', ' ')
                .lineSequence()
                .map { it.replace(Regex("[\\t ]+"), " ").trim() }
                .filter(String::isNotEmpty)
                .joinToString("\n\n")
                .ifBlank { null }
        }
    val authorLine: String get() = authors.takeIf(List<String>::isNotEmpty)?.joinToString(", ") ?: publisher

    fun matchesAuthor(author: String): Boolean {
        val expected = normalizedAuthor(author)
        return expected.isNotEmpty() && authors.any { normalizedAuthor(it) == expected }
    }

    val publishedYear: String? get() = publishedDate?.takeIf { it.length >= 4 }?.take(4)
    val isbnLine: String?
        get() = listOfNotNull(isbn13, isbn10).filter(String::isNotBlank).joinToString(" / ").ifBlank { null }
    val coverURL: URI?
        get() {
            val value = coverImageUrl?.takeIf(String::isNotBlank) ?: return null
            return runCatching { URI(if (value.startsWith("http://")) "https://${value.drop(7)}" else value) }.getOrNull()
        }
    val isAddable: Boolean get() = source.isProvider && !externalId.isNullOrBlank()

    fun replacingCommunityRating(rating: CommunityRating?): BookSearchItem = copy(communityRating = rating)

    private fun normalizedAuthor(author: String): String = Normalizer
        .normalize(author, Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .lowercase(Locale.ROOT)
        .filter(Char::isLetterOrDigit)

    constructor(book: CatalogBook) : this(
        bookID = book.id,
        source = Source.fromWire(book.source),
        externalId = book.externalId,
        title = book.title,
        subtitle = book.subtitle,
        authors = book.authors,
        pageCount = book.pageCount.takeIf { it > 0 },
        publisher = book.publisher,
        coverImageUrl = book.coverImageUrl,
        averageRating = book.averageRatingValue?.let(::Rating),
        ratingsCount = book.ratingsCount,
        description = book.description,
        publishedDate = book.publishedDate,
        mainCategory = book.mainCategory,
        categories = book.categories,
        language = book.language,
        isbn10 = book.isbn10,
        isbn13 = book.isbn13,
        communityRating = book.communityRating,
        existsLocally = true,
    )
}

internal object SourceSerializer : KSerializer<BookSearchItem.Source> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("BookSearchItem.Source", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: BookSearchItem.Source) = encoder.encodeString(value.rawValue)
    override fun deserialize(decoder: Decoder): BookSearchItem.Source = BookSearchItem.Source.fromWire(decoder.decodeString())
}

internal object RatingSerializer : KSerializer<BookSearchItem.Rating> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("BookSearchItem.Rating", PrimitiveKind.DOUBLE)
    override fun serialize(encoder: Encoder, value: BookSearchItem.Rating) = encoder.encodeDouble(value.value)
    override fun deserialize(decoder: Decoder): BookSearchItem.Rating {
        val json = decoder as? JsonDecoder ?: error("Rating must be decoded from JSON")
        val value = json.decodeJsonElement()
        val number = when (value) {
            is JsonPrimitive -> value.doubleOrNull ?: value.content.toDoubleOrNull()
            else -> null
        } ?: throw SerializationException("Rating was neither number nor numeric string")
        return BookSearchItem.Rating(number)
    }
}
