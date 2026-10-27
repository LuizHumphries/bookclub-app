package com.bookclub.app.feature.badges.models

import java.util.Locale
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.descriptors.element
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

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

@Serializable(with = BadgeDefinitionSerializer::class)
data class BadgeDefinition(
    val id: String,
    val family: BadgeFamily,
    val title: String,
    val description: String,
    val threshold: Long?,
    val earnedAt: String?,
    /** Required nullable key in the GET /v1/badges projection. */
    val seenAt: String?,
)

/** Preserve Swift's required nullable seenAt key under the API client's explicitNulls=false. */
private object BadgeDefinitionSerializer : KSerializer<BadgeDefinition> {
    override val descriptor = buildClassSerialDescriptor("BadgeDefinition") {
        element<String>("id")
        element<BadgeFamily>("family")
        element<String>("title")
        element<String>("description")
        element<Long?>("threshold", isOptional = true)
        element<String?>("earnedAt", isOptional = true)
        element<String?>("seenAt")
    }

    override fun deserialize(decoder: Decoder): BadgeDefinition {
        val input = decoder as? JsonDecoder ?: throw SerializationException("BadgeDefinition requires JSON")
        val fields = input.decodeJsonElement().jsonObject
        val required = setOf("id", "family", "title", "description", "seenAt")
        if (!fields.keys.containsAll(required)) throw SerializationException("Missing required badge fields")
        return BadgeDefinition(
            id = input.json.decodeFromJsonElement(fields.getValue("id")),
            family = input.json.decodeFromJsonElement(fields.getValue("family")),
            title = input.json.decodeFromJsonElement(fields.getValue("title")),
            description = input.json.decodeFromJsonElement(fields.getValue("description")),
            threshold = fields["threshold"]?.let { input.json.decodeFromJsonElement<Long?>(it) },
            earnedAt = fields["earnedAt"]?.let { input.json.decodeFromJsonElement<String?>(it) },
            seenAt = input.json.decodeFromJsonElement(fields.getValue("seenAt")),
        )
    }

    override fun serialize(encoder: Encoder, value: BadgeDefinition) {
        val output = encoder as? JsonEncoder ?: throw SerializationException("BadgeDefinition requires JSON")
        output.encodeJsonElement(buildJsonObject {
            put("id", value.id)
            put("family", value.family.wireValue)
            put("title", value.title)
            put("description", value.description)
            put("threshold", value.threshold?.let(::JsonPrimitive) ?: JsonNull)
            put("earnedAt", value.earnedAt?.let(::JsonPrimitive) ?: JsonNull)
            put("seenAt", value.seenAt?.let(::JsonPrimitive) ?: JsonNull)
        })
    }
}

@Serializable
data class BadgeSeenReceipt(
    val id: String,
    val seenAt: String,
)

@Serializable
data class BadgeFamilyProgress(
    val family: BadgeFamily,
    val current: Long?,
    val nextThreshold: Long?,
    val nextBadgeId: String?,
)

@Serializable
data class BadgesResponse(
    val items: List<BadgeDefinition>,
    val families: List<BadgeFamilyProgress>,
)

internal enum class BadgeDisplayState {
    Earned,
    InProgress,
    Locked,
}

internal fun BadgeDefinition.displayState(familyProgress: BadgeFamilyProgress?): BadgeDisplayState {
    if (earnedAt != null) return BadgeDisplayState.Earned
    val current = familyProgress?.current
    val thresholdValue = threshold
    return if (
        family.wireValue in setOf("library_milestones", "reading_milestones", "streak_milestones") &&
        familyProgress?.family == family &&
        current != null && current > 0L &&
        familyProgress.nextBadgeId == id &&
        familyProgress.nextThreshold != null &&
        thresholdValue != null && thresholdValue == familyProgress.nextThreshold &&
        current < thresholdValue
    ) {
        BadgeDisplayState.InProgress
    } else {
        BadgeDisplayState.Locked
    }
}

