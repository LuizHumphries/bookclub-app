package com.bookclub.app.core.product.streak

import java.util.Locale
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/** Server-computed streak tier; the client only maps it to a presentation. */
@Serializable(with = FlameTierSerializer::class)
enum class FlameTier(val wireValue: String) {
    None("none"),
    Ember("ember"),
    Flame("flame"),
    Blaze("blaze"),
    Inferno("inferno"),
    Legend("legend");

    companion object {
        /** An unknown additive tier renders as no tier rather than failing the whole response. */
        fun fromWire(value: String): FlameTier =
            entries.firstOrNull { it.wireValue == value.trim().lowercase(Locale.ROOT) } ?: None
    }
}

private object FlameTierSerializer : KSerializer<FlameTier> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("FlameTier", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: FlameTier) = encoder.encodeString(value.wireValue)
    override fun deserialize(decoder: Decoder): FlameTier = FlameTier.fromWire(decoder.decodeString())
}
