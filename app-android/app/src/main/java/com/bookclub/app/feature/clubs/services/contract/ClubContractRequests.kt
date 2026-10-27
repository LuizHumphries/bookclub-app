package com.bookclub.app.feature.clubs.services.contract

import com.bookclub.app.core.product.PartialDate
import kotlinx.serialization.*
import kotlinx.serialization.encoding.*
import kotlinx.serialization.json.*

@Serializable data class ContractMutationRequest(val clientMutationId: String)
@Serializable(with = PastReadMemberCompletionRequestSerializer::class)
data class PastReadMemberCompletionRequest(val selection: String, val notReadMembershipIds: List<String>)
@Serializable(with = PastReadClubBookRequestSerializer::class)
data class PastReadClubBookRequest(val source: String, val externalId: String, val readOn: PartialDate?,
    val memberCompletion: PastReadMemberCompletionRequest, val rereadMembershipIds: List<String>, val clientMutationId: String)
@Serializable data class ResolvePastReadReviewRequest(val outcome: String, val clientMutationId: String)
@Serializable data class ContractOwnershipPreviewRequest(val candidateMembershipId: String)
@Serializable data class ContractOwnershipTransferRequest(val candidateMembershipId: String, val clientMutationId: String)
internal object PastReadMemberCompletionRequestSerializer : KSerializer<PastReadMemberCompletionRequest> {
    override val descriptor = JsonObject.serializer().descriptor
    override fun serialize(encoder: Encoder, value: PastReadMemberCompletionRequest) = encoder.encodeSerializableValue(JsonObject.serializer(), buildJsonObject {
        put("selection", value.selection)
        if (value.selection == "some_not_read") put("notReadMembershipIds", JsonArray(value.notReadMembershipIds.map(::JsonPrimitive)))
    })
    override fun deserialize(decoder: Decoder): PastReadMemberCompletionRequest = throw SerializationException("Completion requests are encode-only")
}
internal object PastReadClubBookRequestSerializer : KSerializer<PastReadClubBookRequest> {
    override val descriptor = JsonObject.serializer().descriptor
    override fun serialize(encoder: Encoder, value: PastReadClubBookRequest) {
        val output = encoder as? JsonEncoder ?: throw SerializationException("Past Read requests require JSON")
        output.encodeJsonElement(buildJsonObject {
            put("source", value.source); put("externalId", value.externalId)
            value.readOn?.let { put("readOn", it.wireValue); put("readOnPrecision", it.precision.wireValue) }
            put("memberCompletion", output.json.encodeToJsonElement(PastReadMemberCompletionRequest.serializer(), value.memberCompletion))
            if (value.rereadMembershipIds.isNotEmpty()) put("rereadMembershipIds", JsonArray(value.rereadMembershipIds.map(::JsonPrimitive)))
            put("clientMutationId", value.clientMutationId)
        })
    }
    override fun deserialize(decoder: Decoder): PastReadClubBookRequest = throw SerializationException("Past Read requests are encode-only")
}
