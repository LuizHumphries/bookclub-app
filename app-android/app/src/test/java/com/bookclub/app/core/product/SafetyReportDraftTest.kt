package com.bookclub.app.core.product

import com.bookclub.app.feature.clubs.services.contract.SafetyReportDraft
import com.bookclub.app.feature.clubs.services.contract.SafetyReportReason
import com.bookclub.app.feature.clubs.services.contract.SafetyReportTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class SafetyReportDraftTest {
    private val target = SafetyReportTarget.ClubDetails("club-1")

    @Test
    fun editsAreIgnoredAfterSubmissionAndReceipt() {
        val draft = SafetyReportDraft(target).setReason(SafetyReportReason.Harassment)
        val (submitting, submission) = draft.beginSubmission()

        assertEquals(SafetyReportDraft.Phase.Submitting, submitting.phase)
        assertEquals(SafetyReportReason.Harassment, submission?.reason)
        assertSame(submitting, submitting.setReason(SafetyReportReason.Spam))
        assertSame(submitting, submitting.setExplanation("changed"))

        val sent = submitting.markSent()
        assertSame(sent, sent.setReason(SafetyReportReason.Other))
        assertSame(sent, sent.setExplanation("changed"))
    }

    @Test
    fun cancelledSubmissionBecomesRetryableFailure() {
        val draft = SafetyReportDraft(target).setReason(SafetyReportReason.Privacy)
        val (submitting, firstSubmission) = draft.beginSubmission()
        val failed = submitting.markCancelled()

        assertEquals(SafetyReportDraft.Phase.Failed, failed.phase)
        val (retrying, retrySubmission) = failed.retry()
        assertEquals(SafetyReportDraft.Phase.Submitting, retrying.phase)
        assertEquals(firstSubmission?.clientMutationID, retrySubmission?.clientMutationID)
        assertEquals(firstSubmission, retrySubmission)

        val edited = failed.setExplanation("new context")
        assertEquals(SafetyReportDraft.Phase.Editing, edited.phase)
        assertNotEquals(failed.clientMutationID, edited.clientMutationID)
        assertNull(edited.retry().second)
    }
}
