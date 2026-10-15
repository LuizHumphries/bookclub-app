package com.bookclub.app.core.product.safety

import com.bookclub.app.core.product.communitynotes.CommunityNote
import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable
data class SafetyReportReceipt(
    val reportId: String,
    val status: String,
    val submittedAt: String,
    /** Required nullable field: null is valid, omission is a malformed receipt. */
    val closedAt: String?,
    val expiresAt: String,
)

sealed interface SafetyReportTarget {
    val type: String
    val clubId: String?

    /** Addressed by book and opaque note id only, so reporting cannot reveal the author. */
    data class CommunityNote(
        val bookId: String,
        val noteId: String,
    ) : SafetyReportTarget {
        override val type: String = "community_note"
        override val clubId: String? = null
    }

    data class SharedNote(
        override val clubId: String,
        val clubBookId: String,
        val membershipId: String,
        val annotationId: String,
    ) : SafetyReportTarget {
        override val type: String = "shared_note"
    }

    data class PageReaction(
        override val clubId: String,
        val clubBookId: String,
        val membershipId: String,
        val reactionId: String,
    ) : SafetyReportTarget {
        override val type: String = "page_reaction"
    }

    data class MemberProfile(
        override val clubId: String,
        val membershipId: String,
    ) : SafetyReportTarget {
        override val type: String = "member_profile"
    }

    data class ClubDetails(
        override val clubId: String,
    ) : SafetyReportTarget {
        override val type: String = "club_details"
    }
}

enum class SafetyReportReason(val wireValue: String) {
    Harassment("harassment"),
    Hate("hate"),
    SexualContent("sexual_content"),
    Threats("threats"),
    Privacy("privacy"),
    Spam("spam"),
    Other("other"),
}

data class SafetyReportSubmission(
    val target: SafetyReportTarget,
    val reason: SafetyReportReason,
    val explanation: String?,
    val mutationId: String,
)

data class SafetyReportDraft(
    val target: SafetyReportTarget,
    val reason: SafetyReportReason? = null,
    val explanation: String = "",
    val mutationId: String = UUID.randomUUID().toString(),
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
            mutationId = mutationId,
        )

    private fun resetAfterPayloadEdit(): SafetyReportDraft =
        if (phase == Phase.Failed) {
            copy(mutationId = UUID.randomUUID().toString(), phase = Phase.Editing)
        } else {
            this
        }
}
