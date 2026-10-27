package com.bookclub.app.feature.userbook.models

import com.bookclub.app.core.product.userbook.UserBookAnnotationAudience
import com.bookclub.app.core.product.userbook.UserBookAnnotationVisibility
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

@Serializable(with = APIUserBookAnnotationSerializer::class)
data class APIUserBookAnnotation(
    val annotationId: String,
    val ownerUserBookId: String,
    val readingRecordId: String? = null,
    val text: String? = null,
    val reaction: String? = null,
    /** Historical `note` and unknown wire values are normalized to Review. */
    val kind: UserBookAnnotationKind = UserBookAnnotationKind.REVIEW,
    val visibility: String = "all_clubs",
    val clubBookIds: List<String> = emptyList(),
    val page: Long? = null,
    val totalPagesSnapshot: Long? = null,
    val createdAt: String = "",
    val updatedAt: String = "",
    /** Older payloads omit it, which reads as not shared. */
    val sharedWithCommunity: Boolean = false,
    /** Length of text carried by a migrated annotation; longer migrated Reviews stay intact. */
    val migratedTextLength: Int? = null,
) {
    /** A Review holds 2,000 characters; a migrated one keeps the length it arrived with. */
    val characterLimit: Int
        get() = maxOf(kind.characterLimit, migratedTextLength ?: 0)

    /** The switch is offered where the server accepts it: never for a private note. */
    val canShareWithCommunity: Boolean
        get() = UserBookAnnotationVisibility.fromWire(visibility).isSharableWithCommunity

    /** Returns a validated mutation audience when the server supplied a known shape. */
    val audience: UserBookAnnotationAudience?
        get() = runCatching {
            UserBookAnnotationAudience(
                visibility = UserBookAnnotationVisibility.fromWire(visibility),
                clubBookIds = clubBookIds,
            )
        }.getOrNull()
}

private object APIUserBookAnnotationSerializer : KSerializer<APIUserBookAnnotation> {
    private val payloadSerializer = APIUserBookAnnotationPayload.serializer()
    override val descriptor: SerialDescriptor = payloadSerializer.descriptor

    override fun serialize(encoder: Encoder, value: APIUserBookAnnotation) {
        encoder.encodeSerializableValue(payloadSerializer, value.toPayload())
    }

    override fun deserialize(decoder: Decoder): APIUserBookAnnotation =
        decoder.decodeSerializableValue(payloadSerializer).toModel()
}

/** Nullable only at the wire boundary so explicit null has the same default as a missing key. */
@Serializable
private data class APIUserBookAnnotationPayload(
    val annotationId: String,
    val ownerUserBookId: String,
    val readingRecordId: String? = null,
    val text: String? = null,
    val reaction: String? = null,
    val kind: UserBookAnnotationKind? = UserBookAnnotationKind.REVIEW,
    val visibility: String = "all_clubs",
    val clubBookIds: List<String> = emptyList(),
    val page: Long? = null,
    val totalPagesSnapshot: Long? = null,
    val createdAt: String = "",
    val updatedAt: String = "",
    val sharedWithCommunity: Boolean = false,
    val migratedTextLength: Int? = null,
) {
    fun toModel() = APIUserBookAnnotation(
        annotationId = annotationId,
        ownerUserBookId = ownerUserBookId,
        readingRecordId = readingRecordId,
        text = text,
        reaction = reaction,
        kind = kind ?: UserBookAnnotationKind.REVIEW,
        visibility = visibility,
        clubBookIds = clubBookIds,
        page = page,
        totalPagesSnapshot = totalPagesSnapshot,
        createdAt = createdAt,
        updatedAt = updatedAt,
        sharedWithCommunity = sharedWithCommunity,
        migratedTextLength = migratedTextLength,
    )
}

private fun APIUserBookAnnotation.toPayload() = APIUserBookAnnotationPayload(
    annotationId = annotationId,
    ownerUserBookId = ownerUserBookId,
    readingRecordId = readingRecordId,
    text = text,
    reaction = reaction,
    kind = kind,
    visibility = visibility,
    clubBookIds = clubBookIds,
    page = page,
    totalPagesSnapshot = totalPagesSnapshot,
    createdAt = createdAt,
    updatedAt = updatedAt,
    sharedWithCommunity = sharedWithCommunity,
    migratedTextLength = migratedTextLength,
)
