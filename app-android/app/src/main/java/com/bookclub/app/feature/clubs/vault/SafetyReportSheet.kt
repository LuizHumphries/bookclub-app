package com.bookclub.app.feature.clubs.vault

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.core.legal.LegalAccessConfiguration
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.feature.account.openExternalDestination
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.ui.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun SafetyReportSheet(target: SafetyReportTarget, service: ClubContractService,
    supportURL: Uri? = LegalAccessConfiguration.fromBuildConfig.supportUri,
    initialReason: SafetyReportReason? = null, initialExplanation: String = "",
    initialErrorMessage: String? = null, initialReceipt: APISafetyReportReceipt? = null,
    initiallySubmitting: Boolean = false, initiallyFailed: Boolean = false) {
    val copy = LocalProductCopy.current.bookclubCopy(LocalAppSettings.current.language)
    val dismiss = LocalDismiss.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val scope = LocalBookclubTaskScope.current
    val authService = LocalAuthService.current
    val accountID = remember { authService.currentUser?.id }; val session = remember { authService.sessionGeneration }
    fun isCurrentSession() = accountID != null && authService.currentUser?.id == accountID && authService.sessionGeneration == session
    var draft by remember { mutableStateOf(SafetyReportDraft(target, initialReason, initialExplanation).let {
        when { initiallyFailed -> it.beginSubmission().first.markFailed(); initiallySubmitting -> it.beginSubmission().first; else -> it }
    }) }
    var errorMessage by remember { mutableStateOf(initialErrorMessage) }
    var receipt by remember { mutableStateOf(initialReceipt) }
    var didCopyReference by remember { mutableStateOf(false) }
    var choosingReason by remember { mutableStateOf(false) }
    val isSubmitting = draft.phase == SafetyReportDraft.Phase.Submitting
    val sheetDismissAllowed = LocalBookclubSheetDismissAllowed.current
    SideEffect { sheetDismissAllowed?.value = !isSubmitting }
    DisposableEffect(sheetDismissAllowed) { onDispose { sheetDismissAllowed?.value = true } }
    BackHandler(enabled = isSubmitting) {}
    fun reasonLabel(reason: SafetyReportReason) = copy.text(when (reason) {
        SafetyReportReason.Harassment -> "safetyReportHarassment"; SafetyReportReason.Hate -> "safetyReportHate"
        SafetyReportReason.SexualContent -> "safetyReportSexualContent"; SafetyReportReason.Threats -> "safetyReportThreats"
        SafetyReportReason.Privacy -> "safetyReportPrivacy"; SafetyReportReason.Spam -> "safetyReportSpam"; SafetyReportReason.Other -> "safetyReportOther"
    })
    fun submit() {
        if (isSubmitting || !isCurrentSession()) return
        val (next, submission) = if (draft.phase == SafetyReportDraft.Phase.Failed) draft.retry() else draft.beginSubmission()
        draft = next
        if (submission == null) { errorMessage = copy.text("safetyReportChooseReason"); return }
        errorMessage = null
        scope.launch {
            try {
                val returned = service.submitSafetyReport(submission.target, submission.reason, submission.explanation, submission.clientMutationID)
                if (!isCurrentSession()) return@launch
                receipt = returned
                draft = draft.markSent()
            } catch (error: CancellationException) { draft = draft.markCancelled()
            } catch (error: Throwable) {
                if (!isCurrentSession()) return@launch
                draft = draft.markFailed()
                val status = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.status
                errorMessage = copy.text(when (status) { 400 -> "safetyReportBadRequest"; 403 -> "safetyReportForbidden"; 404 -> "safetyReportNotFound";
                    409 -> "safetyReportConflict"; 429 -> "safetyReportRateLimited"; else -> "safetyReportFailed" })
            }
        }
    }
    BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None, topPadding = BookclubSpace.stackMd, bottomPadding = BookclubSpace.stackLg) {
        Text(copy.text("safetyReportTitle"), style = BookclubThemeValues.type.headlineMedium)
        Text(copy.text("safetyReportBody"), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
        Text(copy.text(when (target) { is SafetyReportTarget.ClubDetails -> "safetyReportTargetClub"; is SafetyReportTarget.MemberProfile -> "safetyReportTargetMember";
            is SafetyReportTarget.SharedNote -> "safetyReportTargetNote"; is SafetyReportTarget.PageReaction -> "safetyReportTargetPageReaction"; is SafetyReportTarget.CommunityNote -> "safetyReportTargetCommunityNote" }),
            style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
        val received = receipt
        if (received != null) {
            BookclubNotice(copy.text("safetyReportSent"), false)
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                Text(copy.text("safetyReportReference"), style = BookclubThemeValues.type.labelBold)
                SelectionContainer { Text(received.reportID, style = BookclubThemeValues.type.bodyMedium) }
                BookclubButton(copy.text(if (didCopyReference) "safetyReportReferenceCopied" else "safetyReportCopyReference"),
                    { clipboard.setText(AnnotatedString(received.reportID)); didCopyReference = true }, variant = BookclubButtonVariant.Text, size = BookclubButtonSize.Medium)
                BookclubButton(copy.text("safetyReportSupport"), {
                    errorMessage = if (supportURL == null) copy.text("supportUnavailable") else if (openExternalDestination(context, supportURL)) null else copy.text("legalLinkOpenFailed")
                }, variant = BookclubButtonVariant.Text, size = BookclubButtonSize.Medium)
            }
            errorMessage?.let { BookclubNotice(it, true) }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.labelControl)) {
                Text(copy.text("safetyReportReasonLabel"), style = BookclubThemeValues.type.labelBold)
                Box {
                    TextButton(enabled = !isSubmitting, onClick = { choosingReason = true }) { Text(draft.reason?.let(::reasonLabel) ?: copy.text("safetyReportChooseReason")) }
                    DropdownMenu(choosingReason, { choosingReason = false }) {
                        listOf<SafetyReportReason?>(null).plus(SafetyReportReason.entries).forEach { reason ->
                            DropdownMenuItem(text = { Text(reason?.let(::reasonLabel) ?: copy.text("safetyReportChooseReason")) }, onClick = {
                                draft = draft.setReason(reason); choosingReason = false; if (draft.phase == SafetyReportDraft.Phase.Editing) errorMessage = null
                            })
                        }
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.labelControl)) {
                Text(copy.text("safetyReportExplanationLabel"), style = BookclubThemeValues.type.labelBold)
                OutlinedTextField(draft.explanation, { draft = draft.setExplanation(it); if (draft.phase == SafetyReportDraft.Phase.Editing) errorMessage = null },
                    modifier = Modifier.fillMaxWidth().heightIn(min = BookclubSafetyReportMetric.editorMinimumHeight),
                    placeholder = { Text(copy.text("safetyReportExplanationPlaceholder")) }, textStyle = BookclubThemeValues.type.bodyMedium,
                    shape = RoundedCornerShape(BookclubRadius.small), enabled = !isSubmitting,
                    colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = BookclubThemeValues.colors.surfaceContainerLow,
                        unfocusedContainerColor = BookclubThemeValues.colors.surfaceContainerLow,
                        focusedBorderColor = BookclubThemeValues.colors.outlineVariant, unfocusedBorderColor = BookclubThemeValues.colors.outlineVariant))
            }
            errorMessage?.let { BookclubNotice(it, true) }
            BookclubButton(copy.text(if (draft.phase == SafetyReportDraft.Phase.Failed) "safetyReportRetry" else "safetyReportSubmit"), ::submit,
                size = BookclubButtonSize.Large, enabled = !isSubmitting && draft.reason != null, isLoading = isSubmitting)
        }
        BookclubButton(copy.text(if (receipt == null) "cancelAction" else "doneAction"), dismiss,
            variant = BookclubButtonVariant.Text, size = BookclubButtonSize.Medium, enabled = !isSubmitting)
    }
}
