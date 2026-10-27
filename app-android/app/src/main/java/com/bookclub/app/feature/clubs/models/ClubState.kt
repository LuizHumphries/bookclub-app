package com.bookclub.app.feature.clubs.models

@kotlinx.serialization.Serializable(with = ClubStateSerializer::class)
enum class ClubState(val rawValue: String) {
    Open("open"), Closed("closed"), Unknown("unknown");

    val isReadOnly: Boolean get() = this != Open

    companion object {
        fun from(rawValue: String): ClubState = entries.firstOrNull { it.rawValue == rawValue } ?: Unknown
    }
}

internal object ClubStateSerializer : kotlinx.serialization.KSerializer<ClubState> {
    override val descriptor = kotlinx.serialization.descriptors.PrimitiveSerialDescriptor("ClubState", kotlinx.serialization.descriptors.PrimitiveKind.STRING)
    override fun serialize(encoder: kotlinx.serialization.encoding.Encoder, value: ClubState) = encoder.encodeString(value.rawValue)
    override fun deserialize(decoder: kotlinx.serialization.encoding.Decoder) = ClubState.from(decoder.decodeString())
}
