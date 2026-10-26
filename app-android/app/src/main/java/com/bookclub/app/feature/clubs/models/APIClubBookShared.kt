package com.bookclub.app.feature.clubs.models

@kotlinx.serialization.Serializable(with = APIClubBookSharedSerializer::class)
data class APIClubBookShared(val membershipId: String, val user: APIClubUser, val rating: Double?, val notes: List<String>,
    val trackedPages: Long?, val notesRestricted: Boolean = false, val annotations: List<APIClubBookAnnotation> = emptyList()) {
    val id: String get() = membershipId
}

@kotlinx.serialization.Serializable
private data class APIClubBookSharedWire(val membershipId: String, val user: APIClubUser,
    @kotlinx.serialization.Required val rating: Double? = null, val notes: List<String> = emptyList(),
    val trackedPages: Long? = null, val notesRestricted: Boolean = false)
internal object APIClubBookSharedSerializer : kotlinx.serialization.KSerializer<APIClubBookShared> {
    override val descriptor = APIClubBookSharedWire.serializer().descriptor
    override fun deserialize(decoder: kotlinx.serialization.encoding.Decoder): APIClubBookShared {
        val value = decoder.decodeSerializableValue(APIClubBookSharedWire.serializer())
        return APIClubBookShared(value.membershipId, value.user, value.rating, if (value.notesRestricted) emptyList() else value.notes, value.trackedPages, value.notesRestricted)
    }
    override fun serialize(encoder: kotlinx.serialization.encoding.Encoder, value: APIClubBookShared) = encoder.encodeSerializableValue(APIClubBookSharedWire.serializer(),
        APIClubBookSharedWire(value.membershipId, value.user, value.rating, value.notes, value.trackedPages, value.notesRestricted))
}
