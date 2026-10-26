package com.bookclub.app.feature.clubs.services.contract

/** Forward-compatible wire values; unknown actions never acquire a known capability. */
@kotlinx.serialization.Serializable(with = ClubActionSerializer::class)
data class ClubAction(val rawValue: String) {
    companion object {
        val Edit = ClubAction("edit_club")
        val Delete = ClubAction("delete_club")
        val Close = ClubAction("close_club")
        val Reopen = ClubAction("reopen_club")
        val allCases = listOf(Edit, Delete, Close, Reopen)
    }
}

@kotlinx.serialization.Serializable(with = MembershipActionSerializer::class)
data class MembershipAction(val rawValue: String) {
    companion object {
        val Block = MembershipAction("block")
        val Unblock = MembershipAction("unblock")
        val Remove = MembershipAction("remove")
        val Promote = MembershipAction("promote")
        val Demote = MembershipAction("demote")
        val TransferOwnership = MembershipAction("transfer_ownership")
        val LeaveClub = MembershipAction("leave_club")
        val allCases = listOf(Block, Unblock, Remove, Promote, Demote, TransferOwnership, LeaveClub)
    }
}

internal object ClubActionSerializer : kotlinx.serialization.KSerializer<ClubAction> {
    override val descriptor = kotlinx.serialization.descriptors.PrimitiveSerialDescriptor("ClubAction", kotlinx.serialization.descriptors.PrimitiveKind.STRING)
    override fun serialize(encoder: kotlinx.serialization.encoding.Encoder, value: ClubAction) = encoder.encodeString(value.rawValue)
    override fun deserialize(decoder: kotlinx.serialization.encoding.Decoder) = ClubAction(decoder.decodeString())
}

internal object MembershipActionSerializer : kotlinx.serialization.KSerializer<MembershipAction> {
    override val descriptor = kotlinx.serialization.descriptors.PrimitiveSerialDescriptor("MembershipAction", kotlinx.serialization.descriptors.PrimitiveKind.STRING)
    override fun serialize(encoder: kotlinx.serialization.encoding.Encoder, value: MembershipAction) = encoder.encodeString(value.rawValue)
    override fun deserialize(decoder: kotlinx.serialization.encoding.Decoder) = MembershipAction(decoder.decodeString())
}

@kotlinx.serialization.Serializable
@JvmInline value class InvitationStatus(val rawValue: String) {
    companion object {
        val Open = InvitationStatus("open")
        val Accepted = InvitationStatus("accepted")
        val Revoked = InvitationStatus("revoked")
        val CapacityRejected = InvitationStatus("capacity_rejected")
        val CreatorBlocked = InvitationStatus("creator_blocked")
        val Expired = InvitationStatus("expired")
        val allCases = listOf(Open, Accepted, Revoked, CapacityRejected, CreatorBlocked, Expired)
    }
}

@kotlinx.serialization.Serializable
@JvmInline value class ClubReadingOutcome(val rawValue: String) {
    companion object {
        val Read = ClubReadingOutcome("read")
        val Abandoned = ClubReadingOutcome("abandoned")
        val Withdrawn = ClubReadingOutcome("withdrawn")
        val NotRead = ClubReadingOutcome("not_read")
        val allCases = listOf(Read, Abandoned, Withdrawn, NotRead)
    }
}

@kotlinx.serialization.Serializable
@JvmInline value class InvitationCloseReason(val rawValue: String) {
    companion object {
        val Accepted = InvitationCloseReason("accepted")
        val Revoked = InvitationCloseReason("revoked")
        val CapacityRejected = InvitationCloseReason("capacity_rejected")
        val CreatorBlocked = InvitationCloseReason("creator_blocked")
        val allCases = listOf(Accepted, Revoked, CapacityRejected, CreatorBlocked)
    }
}
