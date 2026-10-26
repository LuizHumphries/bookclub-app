package com.bookclub.app.feature.streak.daylog

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** The API's verdict; future or malformed values retain the non-claiming Unknown result. */
@Serializable(with = ActivityDayReasonSerializer::class)
enum class ActivityDayReason(val rawValue: String) {
    Counted("counted"), NoAdvancement("no_advancement"), PartialDate("partial_date"),
    OutsideWindow("outside_window"), NotAdjacent("not_adjacent"), Unknown("unknown");
    companion object {
        fun fromWire(wire: String?): ActivityDayReason = entries.firstOrNull { it.rawValue == wire } ?: Unknown
    }
}
object ActivityDayReasonSerializer : KSerializer<ActivityDayReason> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("ActivityDayReason", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: ActivityDayReason) = encoder.encodeString(value.rawValue)
    override fun deserialize(decoder: Decoder): ActivityDayReason {
        val wire = if (decoder is JsonDecoder) (decoder.decodeJsonElement() as? JsonPrimitive)?.contentOrNull
            else runCatching { decoder.decodeString() }.getOrNull()
        return ActivityDayReason.fromWire(wire)
    }
}
