package com.bookclub.app.feature.clubs.models

import com.bookclub.app.feature.library.models.BookSummary
import com.bookclub.app.feature.userbook.models.APIBook
import kotlinx.serialization.*
import kotlinx.serialization.descriptors.*
import kotlinx.serialization.encoding.*
import kotlinx.serialization.json.*

@Serializable
data class APIClubListSummaryResponse(val memberCount: Int, val bookCount: Int, val bookConnections: List<BookConnection>, val viewerReading: ViewerReading? = null) {
    @Serializable data class BookConnection(val bookId: String, val externalId: String? = null, val hasViewerReading: Boolean)
    @Serializable data class ViewerReading(val clubBookId: String, val book: APIBook, val trackedPages: Long, val readerCount: Int)
}
@Serializable(with = APIClubListItemResponseSerializer::class)
data class APIClubListItemResponse(val club: APIClubSuccessResponse, val summary: APIClubListSummaryResponse) {
    fun asSummary(): ClubSummary = ClubSummary(club.asAPIClub(), summary.memberCount,
        summary.viewerReading?.let { ClubReading(BookSummary(it.book), it.book.pageCount.toLong().coerceAtLeast(0L), it.trackedPages.coerceAtLeast(0L), it.readerCount.coerceAtLeast(1)) },
        summary.bookCount, summary.bookConnections.map { ClubBookConnection(it.bookId, it.externalId, it.hasViewerReading) })
}
internal object APIClubListItemResponseSerializer : KSerializer<APIClubListItemResponse> {
    override val descriptor = buildClassSerialDescriptor("APIClubListItemResponse")
    override fun deserialize(decoder: Decoder): APIClubListItemResponse {
        val input = decoder as? JsonDecoder ?: throw SerializationException("Club response requires JSON")
        val value = input.decodeJsonElement().jsonObject
        val club = input.json.decodeFromJsonElement<APIClubSuccessResponse>(value)
        val summary = value["summary"] ?: throw SerializationException("Missing Club summary")
        return APIClubListItemResponse(club, input.json.decodeFromJsonElement(summary))
    }
    override fun serialize(encoder: Encoder, value: APIClubListItemResponse) {
        val output = encoder as? JsonEncoder ?: throw SerializationException("Club response requires JSON")
        val fields = output.json.encodeToJsonElement(value.club).jsonObject.toMutableMap()
        fields["summary"] = output.json.encodeToJsonElement(value.summary)
        output.encodeJsonElement(JsonObject(fields))
    }
}
