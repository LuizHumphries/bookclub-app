package com.bookclub.app.feature.clubs.members

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.legal.LegalAccessConfiguration
import com.bookclub.app.core.product.communitynotes.CommunityNote
import com.bookclub.app.core.product.safety.SafetyReportDraft
import com.bookclub.app.core.product.safety.SafetyReportReason
import com.bookclub.app.core.product.safety.SafetyReportTarget
import com.bookclub.app.feature.clubs.overview.CancelSheet
import com.bookclub.app.feature.clubs.overview.ClubSheetColumn
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubChip
import com.bookclub.app.ui.components.BookclubField
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubTextButton
import com.bookclub.app.feature.account.openExternalDestination
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun SafetyReportSheet(
    sheet: ProductSheet.SafetyReport,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val reportState = state.product.clubs
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var draft by remember(sheet.presentationId) {
        mutableStateOf(
            SafetyReportDraft(
                target = sheet.target,
                reason = sheet.initialReason,
                explanation = sheet.initialExplanation,
            ),
        )
    }
    var didCopyReference by remember(sheet.presentationId) { mutableStateOf(false) }
    var supportError by remember(sheet.presentationId) { mutableStateOf<String?>(null) }
    val isSubmitting = reportState.safetyReportIsSubmitting
    val receipt = reportState.safetyReportReceipt

    LaunchedEffect(reportState.safetyReportError, receipt) {
        if (reportState.safetyReportError != null) {
            draft = draft.markFailed()
        } else if (receipt != null) {
            draft = draft.markSent()
        }
    }

    fun payloadChanged() {
        if (reportState.safetyReportError != null) actions.clearSafetyReportError()
    }

    ClubSheetColumn {
        Text(copy.text("safetyReportTitle", language), style = BookclubThemeValues.type.headlineMedium)
        Text(
            copy.text("safetyReportBody", language),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        Text(
            safetyReportTargetLabel(sheet.target, copy, language),
            style = BookclubThemeValues.type.labelSmall,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )

        if (receipt != null) {
            BookclubNotice(copy.text("safetyReportSent", language), false)
            Text(copy.text("safetyReportReference", language), style = BookclubThemeValues.type.labelBold)
            Text(receipt.reportId, style = BookclubThemeValues.type.bodyMedium)
            BookclubTextButton(
                label = if (didCopyReference) {
                    copy.text("safetyReportReferenceCopied", language)
                } else {
                    copy.text("safetyReportCopyReference", language)
                },
                onClick = {
                    clipboard.setText(AnnotatedString(receipt.reportId))
                    didCopyReference = true
                },
            )
            BookclubTextButton(
                label = copy.text("safetyReportSupport", language),
                onClick = {
                    val supportUri = LegalAccessConfiguration.fromBuildConfig.supportUri
                    supportError = when {
                        supportUri == null -> copy.text("supportUnavailable", language)
                        openExternalDestination(context, supportUri) -> null
                        else -> copy.text("legalLinkOpenFailed", language)
                    }
                },
            )
            supportError?.let { BookclubNotice(it, true) }
            BookclubButton(
                copy.text("doneAction", language),
                onClick = actions.dismissSheet,
                variant = BookclubButtonVariant.Text,
                size = BookclubButtonSize.Medium,
                enabled = !isSubmitting,
            )
        } else {
            Text(
                copy.text("safetyReportReasonLabel", language),
                style = BookclubThemeValues.type.labelBold,
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
            ) {
                SafetyReportReason.entries.forEach { value ->
                    BookclubChip(
                        label = safetyReportReasonLabel(value, copy, language),
                        selected = draft.reason == value,
                        onClick = {
                            draft = draft.setReason(value)
                            supportError = null
                            payloadChanged()
                        },
                        enabled = !isSubmitting,
                    )
                }
            }

            BookclubField(
                label = copy.text("safetyReportExplanationLabel", language),
                placeholder = copy.text("safetyReportExplanationPlaceholder", language),
                value = draft.explanation,
                onValueChange = { value ->
                    draft = draft.setExplanation(value)
                    payloadChanged()
                },
                minLines = 4,
                maxLines = 6,
                enabled = !isSubmitting,
            )

            reportState.safetyReportError?.let { BookclubNotice(it, true) }

            BookclubButton(
                copy.text(
                    if (reportState.safetyReportError != null) "safetyReportRetry" else "safetyReportSubmit",
                    language,
                ),
                onClick = {
                    val (updatedDraft, submission) = if (draft.phase == SafetyReportDraft.Phase.Failed) {
                        draft.retry()
                    } else {
                        draft.beginSubmission()
                    }
                    draft = updatedDraft
                    submission?.let {
                        actions.submitSafetyReport(
                            it.target,
                            sheet.presentationId,
                            it.reason,
                            it.explanation,
                            it.mutationId,
                        )
                    }
                },
                enabled = draft.reason != null && !isSubmitting,
                isLoading = isSubmitting,
            )
            CancelSheet(language, copy, actions, enabled = !isSubmitting)
        }
    }
}

private fun safetyReportTargetLabel(
    target: SafetyReportTarget,
    copy: ProductCopy,
    language: ProductLanguage,
): String = when (target) {
    is SafetyReportTarget.ClubDetails -> copy.text("safetyReportTargetClub", language)
    is SafetyReportTarget.MemberProfile -> copy.text("safetyReportTargetMember", language)
    is SafetyReportTarget.SharedNote -> copy.text("safetyReportTargetNote", language)
    is SafetyReportTarget.PageReaction -> copy.text("safetyReportTargetPageReaction", language)
    is SafetyReportTarget.CommunityNote -> copy.text("safetyReportTargetCommunityNote", language)
}

private fun safetyReportReasonLabel(
    reason: SafetyReportReason,
    copy: ProductCopy,
    language: ProductLanguage,
): String = copy.text(
    when (reason) {
        SafetyReportReason.Harassment -> "safetyReportHarassment"
        SafetyReportReason.Hate -> "safetyReportHate"
        SafetyReportReason.SexualContent -> "safetyReportSexualContent"
        SafetyReportReason.Threats -> "safetyReportThreats"
        SafetyReportReason.Privacy -> "safetyReportPrivacy"
        SafetyReportReason.Spam -> "safetyReportSpam"
        SafetyReportReason.Other -> "safetyReportOther"
    },
    language,
)
