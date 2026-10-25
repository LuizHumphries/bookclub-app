package com.bookclub.app.core.product.reactions

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonEncoder

/** Input union: text with at most one emoji, or a single emoji on its own. */
sealed interface PageReactionContentInput {
    data class Text(val value: String, val emoji: String? = null) : PageReactionContentInput
    data class Emoji(val value: String) : PageReactionContentInput
}

/** Server content projection. Unknown kinds fail closed instead of becoming a guessed preset. */
@Serializable(with = PageReactionContentSerializer::class)
sealed interface PageReactionContent {
    data class Text(val value: String, val emoji: String? = null) : PageReactionContent
    data class Emoji(val value: String) : PageReactionContent
}

object PageReactionContentSerializer : KSerializer<PageReactionContent> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("PageReactionContent", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): PageReactionContent {
        val jsonDecoder = decoder as? JsonDecoder ?: throw SerializationException("PageReaction requires JSON")
        return decodePageReactionContent(jsonDecoder.decodeJsonElement())
    }

    override fun serialize(encoder: Encoder, value: PageReactionContent) {
        val jsonEncoder = encoder as? JsonEncoder ?: throw SerializationException("PageReaction requires JSON")
        jsonEncoder.encodeJsonElement(value.toJsonElement())
    }
}
