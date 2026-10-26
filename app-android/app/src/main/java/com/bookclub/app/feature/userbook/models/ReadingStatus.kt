package com.bookclub.app.feature.userbook.models

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

@Serializable(with = ReadingStatusSerializer::class)
enum class ReadingStatus(val wireValue: String) {
    reading("reading"),
    paused("paused"),
    completed("completed"),
    abandoned("abandoned"),
    unknown("unknown");

    companion object {
        fun fromWire(value: String): ReadingStatus = entries.firstOrNull { it.wireValue == value } ?: unknown
    }
}

object ReadingStatusSerializer : KSerializer<ReadingStatus> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("ReadingStatus", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: ReadingStatus) = encoder.encodeString(value.wireValue)

    override fun deserialize(decoder: Decoder): ReadingStatus = ReadingStatus.fromWire(decoder.decodeString())
}
