package com.bookclub.app.core.product.reactions

import com.bookclub.app.core.product.clubs.Club
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/** PageReaction visibility values are case-sensitive contract values. */
@Serializable(with = PageReactionVisibilitySerializer::class)
enum class PageReactionVisibility(val wireValue: String) {
    AllClubs("all_clubs"),
    Private("private"),
    Club("club"),
}

object PageReactionVisibilitySerializer : KSerializer<PageReactionVisibility> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("PageReactionVisibility", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): PageReactionVisibility = when (decoder.decodeString()) {
        "all_clubs" -> PageReactionVisibility.AllClubs
        "private" -> PageReactionVisibility.Private
        "club" -> PageReactionVisibility.Club
        else -> throw SerializationException("Unknown PageReaction visibility")
    }

    override fun serialize(encoder: Encoder, value: PageReactionVisibility) {
        encoder.encodeString(value.wireValue)
    }
}
