package com.bookclub.app.feature.clubs.models

import com.bookclub.app.feature.clubs.services.contract.MembershipAction

@kotlinx.serialization.Serializable(with = APIClubUserSerializer::class)
class APIClubUser(
    val id: String,
    name: String?,
    avatarPreset: String?,
    val isRestricted: Boolean = false,
) {
    val name: String? = name.takeUnless { isRestricted }
    val avatarPreset: String? = avatarPreset.takeUnless { isRestricted }
    val avatarID: String get() = if (isRestricted) "" else id
    override fun equals(other: Any?): Boolean = other is APIClubUser && other.id == id && other.name == name && other.avatarPreset == avatarPreset && other.isRestricted == isRestricted
    override fun hashCode(): Int = listOf(id, name, avatarPreset, isRestricted).hashCode()

}

@kotlinx.serialization.Serializable
data class APIClubMembership(
    val id: String,
    val role: String,
    val state: String,
    val joinedAt: String? = null,
    val blockedAt: String? = null,
    val createdAt: String,
    val updatedAt: String,
    val user: APIClubUser? = null,
    val availableActions: List<MembershipAction>? = null,
)

@kotlinx.serialization.Serializable
private data class APIClubUserWire(val id: String, val name: String? = null, val avatarPreset: String? = null, val isRestricted: Boolean = false)
internal object APIClubUserSerializer : kotlinx.serialization.KSerializer<APIClubUser> {
    override val descriptor = APIClubUserWire.serializer().descriptor
    override fun serialize(encoder: kotlinx.serialization.encoding.Encoder, value: APIClubUser) = encoder.encodeSerializableValue(APIClubUserWire.serializer(), APIClubUserWire(value.id, value.name, value.avatarPreset, value.isRestricted))
    override fun deserialize(decoder: kotlinx.serialization.encoding.Decoder): APIClubUser {
        val value = decoder.decodeSerializableValue(APIClubUserWire.serializer())
        return APIClubUser(value.id, value.name, value.avatarPreset, value.isRestricted)
    }
}
