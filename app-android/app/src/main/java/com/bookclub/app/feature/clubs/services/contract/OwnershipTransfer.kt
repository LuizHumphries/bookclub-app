package com.bookclub.app.feature.clubs.services.contract

import com.bookclub.app.feature.clubs.models.APIClub
import com.bookclub.app.feature.clubs.models.APIClubMembership
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
@JvmInline
value class OwnershipTransferRejectionReason(val rawValue: String) {
    companion object {
        val MembershipNotFound = OwnershipTransferRejectionReason("MEMBERSHIP_NOT_FOUND")
        val MembershipNotActive = OwnershipTransferRejectionReason("MEMBERSHIP_NOT_ACTIVE")
        val MembershipRoleConflict = OwnershipTransferRejectionReason("MEMBERSHIP_ROLE_CONFLICT")
        val UserClubLimitReached = OwnershipTransferRejectionReason("USER_CLUB_LIMIT_REACHED")
    }
}
@Serializable
data class OwnershipTransferPolicy(val maxOpenOwnedClubs: Int, val openOwnedClubs: Int, val openOwnedClubsAfterTransfer: Int)
@Serializable
data class OwnershipTransferPreview(@SerialName("candidateMembershipId") val candidateMembershipID: String,
    val eligible: Boolean, @kotlinx.serialization.Required val rejectionReason: OwnershipTransferRejectionReason? = null, val policy: OwnershipTransferPolicy) {
    val candidateMembershipId get() = candidateMembershipID
}
@Serializable(with = OwnershipTransferResultSerializer::class)
data class OwnershipTransferResult(val club: APIClub, val newOwnerMembership: APIClubMembership, val previousOwnerMembership: APIClubMembership)

@Serializable
private data class OwnershipTransferWire(val club: com.bookclub.app.feature.clubs.models.APIClubSuccessResponse,
    val newOwnerMembership: APIClubMembership, val previousOwnerMembership: APIClubMembership)
internal object OwnershipTransferResultSerializer : kotlinx.serialization.KSerializer<OwnershipTransferResult> {
    override val descriptor = OwnershipTransferWire.serializer().descriptor
    override fun deserialize(decoder: kotlinx.serialization.encoding.Decoder): OwnershipTransferResult {
        val value = decoder.decodeSerializableValue(OwnershipTransferWire.serializer())
        return OwnershipTransferResult(value.club.asAPIClub(), value.newOwnerMembership, value.previousOwnerMembership)
    }
    override fun serialize(encoder: kotlinx.serialization.encoding.Encoder, value: OwnershipTransferResult) {
        throw kotlinx.serialization.SerializationException("Ownership transfer responses are decode-only")
    }
}
