package com.bookclub.app.core.product.badges

import java.util.Locale
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/** Stable server family values with an additive unknown fallback. */
@Serializable(with = BadgeFamilySerializer::class)
data class BadgeFamily(val wireValue: String) {
    companion object {
        val FirstEvents = BadgeFamily("first_events")
        val Specials = BadgeFamily("specials")
        val LibraryMilestones = BadgeFamily("library_milestones")
        val ReadingMilestones = BadgeFamily("reading_milestones")
        val StreakMilestones = BadgeFamily("streak_milestones")
        val Duration = BadgeFamily("duration")
        fun fromWire(value: String): BadgeFamily = when (value.trim().lowercase(Locale.ROOT)) {
            "first_events" -> FirstEvents
            "special", "specials" -> Specials
            "library_milestones" -> LibraryMilestones
            "reading_milestones" -> ReadingMilestones
            "streak_milestones" -> StreakMilestones
            "duration" -> Duration
            else -> BadgeFamily(value)
        }
    }
}

private object BadgeFamilySerializer : KSerializer<BadgeFamily> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("BadgeFamily", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: BadgeFamily) = encoder.encodeString(value.wireValue)
    override fun deserialize(decoder: Decoder): BadgeFamily = BadgeFamily.fromWire(decoder.decodeString())
}
