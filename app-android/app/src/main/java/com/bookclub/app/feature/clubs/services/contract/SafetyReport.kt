package com.bookclub.app.feature.clubs.services.contract

import java.util.UUID
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
data class APISafetyReportReceipt(
    @SerialName("reportId") val reportID: String,
    val status: String,
    val submittedAt: String,
    /** Required nullable field: null is valid, omission is a malformed receipt. */
    val closedAt: String?,
    val expiresAt: String,
)

@Serializable(with = SafetyReportTargetSerializer::class)
sealed interface SafetyReportTarget {
    val type: String
    val clubID: String?

    /** Addressed by book and opaque note id only, so reporting cannot reveal the author. */
    data class CommunityNote(
        val bookID: String,
        val noteID: String,
    ) : SafetyReportTarget {
        override val type: String = "community_note"
        override val clubID: String? = null
    }

    data class SharedNote(
        override val clubID: String,
        val clubBookID: String,
        val membershipID: String,
        val annotationID: String,
    ) : SafetyReportTarget {
        override val type: String = "shared_note"
    }

    data class PageReaction(
        override val clubID: String,
        val clubBookID: String,
        val membershipID: String,
        val reactionID: String,
    ) : SafetyReportTarget {
        override val type: String = "page_reaction"
    }

    data class MemberProfile(
        override val clubID: String,
        val membershipID: String,
    ) : SafetyReportTarget {
        override val type: String = "member_profile"
    }

    data class ClubDetails(
        override val clubID: String,
    ) : SafetyReportTarget {
        override val type: String = "club_details"
    }
}

@Serializable
enum class SafetyReportReason(val rawValue: String) {
    @SerialName("harassment") Harassment("harassment"),
    @SerialName("hate") Hate("hate"),
    @SerialName("sexual_content") SexualContent("sexual_content"),
    @SerialName("threats") Threats("threats"),
    @SerialName("privacy") Privacy("privacy"),
    @SerialName("spam") Spam("spam"),
    @SerialName("other") Other("other"),
}

@Serializable
data class SafetyReportRequest(
    val target: SafetyReportTarget,
    val reason: SafetyReportReason,
    val explanation: String?,
    val clientMutationId: String,
)

/** Kotlin's serializer adapter for Swift's associated-value Encodable target. */
internal object SafetyReportTargetSerializer : KSerializer<SafetyReportTarget> {
    override val descriptor = buildClassSerialDescriptor("SafetyReportTarget")
    override fun deserialize(decoder: Decoder): SafetyReportTarget =
        throw SerializationException("Safety report targets are encode-only")
    override fun serialize(encoder: Encoder, value: SafetyReportTarget) {
        val jsonEncoder = encoder as? JsonEncoder ?: throw SerializationException("Safety report targets require JSON")
        jsonEncoder.encodeJsonElement(buildJsonObject {
            put("type", value.type)
            value.clubID?.let { put("clubId", it) }
            when (value) {
                is SafetyReportTarget.CommunityNote -> { put("bookId", value.bookID); put("noteId", value.noteID) }
                is SafetyReportTarget.SharedNote -> {
                    put("clubBookId", value.clubBookID); put("membershipId", value.membershipID); put("annotationId", value.annotationID)
                }
                is SafetyReportTarget.PageReaction -> {
                    put("clubBookId", value.clubBookID); put("membershipId", value.membershipID); put("reactionId", value.reactionID)
                }
                is SafetyReportTarget.MemberProfile -> put("membershipId", value.membershipID)
                is SafetyReportTarget.ClubDetails -> Unit
            }
        })
    }
}

data class SafetyReportSubmission(
    val target: SafetyReportTarget,
    val reason: SafetyReportReason,
    val explanation: String?,
    val clientMutationID: String,
)

data class SafetyReportDraft(
    val target: SafetyReportTarget,
    val reason: SafetyReportReason? = null,
    val explanation: String = "",
    val clientMutationID: String = UUID.randomUUID().toString(),
    val phase: Phase = Phase.Editing,
) {
    enum class Phase { Editing, Submitting, Failed, Sent, Cancelled }

    fun setReason(value: SafetyReportReason?): SafetyReportDraft {
        if (phase != Phase.Editing && phase != Phase.Failed) return this
        return copy(reason = value).resetAfterPayloadEdit()
    }

    fun setExplanation(value: String): SafetyReportDraft {
        if (phase != Phase.Editing && phase != Phase.Failed) return this
        return copy(explanation = value.take(1000)).resetAfterPayloadEdit()
    }

    fun beginSubmission(): Pair<SafetyReportDraft, SafetyReportSubmission?> {
        val selectedReason = reason ?: return this to null
        if (phase != Phase.Editing) return this to null
        return copy(phase = Phase.Submitting) to submission(selectedReason)
    }

    fun retry(): Pair<SafetyReportDraft, SafetyReportSubmission?> {
        val selectedReason = reason ?: return this to null
        if (phase != Phase.Failed) return this to null
        return copy(phase = Phase.Submitting) to submission(selectedReason)
    }

    fun markSent(): SafetyReportDraft =
        if (phase == Phase.Submitting) copy(phase = Phase.Sent) else this

    fun markFailed(): SafetyReportDraft =
        if (phase == Phase.Submitting) copy(phase = Phase.Failed) else this

    fun markCancelled(): SafetyReportDraft =
        if (phase == Phase.Submitting) copy(phase = Phase.Failed) else this

    fun cancel(): SafetyReportDraft? =
        if (phase == Phase.Submitting) null else copy(phase = Phase.Cancelled)

    private fun submission(selectedReason: SafetyReportReason): SafetyReportSubmission =
        SafetyReportSubmission(
            target = target,
            reason = selectedReason,
            explanation = explanation.trim().takeIf(String::isNotEmpty),
            clientMutationID = clientMutationID,
        )

    private fun resetAfterPayloadEdit(): SafetyReportDraft =
        if (phase == Phase.Failed) {
            copy(clientMutationID = UUID.randomUUID().toString(), phase = Phase.Editing)
        } else {
            this
        }
}
