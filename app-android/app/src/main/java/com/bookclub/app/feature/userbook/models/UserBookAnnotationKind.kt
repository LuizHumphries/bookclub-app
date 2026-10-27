package com.bookclub.app.feature.userbook.models

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/**
 * The reader's one review of a book. Older rows may still say `note` on the wire;
 * those rows are Reviews in the current product and therefore decode as Review.
 */
@Serializable(with = UserBookAnnotationKindSerializer::class)
enum class UserBookAnnotationKind {
    REVIEW;

    val rawValue: String get() = "review"
    val characterLimit: Int get() = reviewLimit

    companion object {
        const val reviewLimit: Int = 2_000
    }
}

private object UserBookAnnotationKindSerializer : KSerializer<UserBookAnnotationKind> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("UserBookAnnotationKind", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: UserBookAnnotationKind) {
        encoder.encodeString(value.rawValue)
    }

    override fun deserialize(decoder: Decoder): UserBookAnnotationKind {
        // The API still returns historical `note` values and may add values later.
        // iOS deliberately maps every wire string to Review, so keep that contract.
        decoder.decodeString()
        return UserBookAnnotationKind.REVIEW
    }
}
