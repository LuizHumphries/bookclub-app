package com.bookclub.app.feature.clubs.detail.models

import com.bookclub.app.core.network.NullableUpdate
import com.bookclub.app.feature.clubs.services.contract.ClubReadingMode
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.*

@Serializable
data class ClubMutationRequest(
    val name: String,
    val description: String?,
    val avatarPreset: String?,
    val clientMutationId: String,
    val readingMode: String? = null,
    val sharedReadingDurationDays: Int? = null,
    val lateJoinPolicy: String? = null,
    val allowsReadingImport: Boolean? = null,
)

@Serializable
data class ClubBookMutationRequest(val source: String, val externalId: String, val clientMutationId: String)
@Serializable
data class ClubInvitationRequest(val clientMutationId: String)
@Serializable
data class ClubCommandRequest(val clientMutationId: String)

/** NullableUpdate preserves Swift's String?? distinction between omission and explicit removal. */
@Serializable(with = ClubUpdateRequestSerializer::class)
data class ClubUpdateRequest(
    val name: String?,
    val description: NullableUpdate<String>,
    val avatarPreset: NullableUpdate<String>,
    val allowsReadingImport: Boolean?,
    val clientMutationId: String,
    val readingMode: ClubReadingMode? = null,
    val sharedReadingDurationDays: Int? = null,
    val lateJoinPolicy: ClubLateJoinPolicy? = null,
)

internal object ClubUpdateRequestSerializer : KSerializer<ClubUpdateRequest> {
    override val descriptor = buildClassSerialDescriptor("ClubUpdateRequest")
    override fun deserialize(decoder: Decoder): ClubUpdateRequest = throw SerializationException("Club update requests are encode-only")
    override fun serialize(encoder: Encoder, value: ClubUpdateRequest) {
        val json = encoder as? JsonEncoder ?: throw SerializationException("Club update requests require JSON")
        json.encodeJsonElement(buildJsonObject {
            value.name?.let { put("name", it) }
            if (value.description is NullableUpdate.Value) put("description", value.description.value?.let(::JsonPrimitive) ?: JsonNull)
            if (value.avatarPreset is NullableUpdate.Value) put("avatarPreset", value.avatarPreset.value?.let(::JsonPrimitive) ?: JsonNull)
            value.allowsReadingImport?.let { put("allowsReadingImport", it) }
            value.readingMode?.let { put("readingMode", it.rawValue) }
            value.sharedReadingDurationDays?.let { put("sharedReadingDurationDays", it) }
            value.lateJoinPolicy?.let { put("lateJoinPolicy", it.rawValue) }
            put("clientMutationId", value.clientMutationId)
        })
    }
}
