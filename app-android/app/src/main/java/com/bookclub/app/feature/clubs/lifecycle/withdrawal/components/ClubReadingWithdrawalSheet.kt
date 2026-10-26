package com.bookclub.app.feature.clubs.lifecycle.withdrawal.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.lifecycle.withdrawal.models.*
import com.bookclub.app.ui.LocalBookclubTaskScope
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import kotlinx.coroutines.launch

@Composable
internal fun ClubReadingWithdrawalSheet(bookTitle: String, clubName: String, copy: BookclubCopy,
    phase: ClubReadingWithdrawalPhase, failure: ClubReadingWithdrawalFailure?, retryTarget: ClubReadingWithdrawalRetryTarget,
    requiresExplicitResolution: Boolean, onConfirm: suspend () -> Unit, onRetry: suspend () -> Unit, onCancel: () -> Unit) {
    val scope = LocalBookclubTaskScope.current
    val isWorking = phase == ClubReadingWithdrawalPhase.Withdrawing || phase == ClubReadingWithdrawalPhase.Refreshing
    val failureMessage = failure?.let { copy.text(when (it) {
        ClubReadingWithdrawalFailure.Connectivity -> "clubRemoveReadingConnectivityFailed"
        ClubReadingWithdrawalFailure.Refresh -> "clubRemoveReadingRefreshFailed"
        ClubReadingWithdrawalFailure.NotActive -> "clubRemoveReadingNotActive"
        ClubReadingWithdrawalFailure.NotFound -> "clubRemoveReadingNotFound"
        ClubReadingWithdrawalFailure.ClubClosed -> "clubRemoveReadingClubClosed"
        ClubReadingWithdrawalFailure.MembershipNotActive -> "clubRemoveReadingMembershipInactive"
        ClubReadingWithdrawalFailure.Forbidden -> "clubRemoveReadingForbidden"
        ClubReadingWithdrawalFailure.IdempotencyKeyReused -> "clubRemoveReadingIdempotencyFailed"
        is ClubReadingWithdrawalFailure.Unknown -> "clubRemoveReadingUnknown"
    }) }
    val title = copy.text(when {
        phase == ClubReadingWithdrawalPhase.Withdrawing -> "clubRemoveReadingInProgress"
        phase == ClubReadingWithdrawalPhase.Refreshing -> "clubRemoveReadingRefreshing"
        phase == ClubReadingWithdrawalPhase.RetryableFailure && retryTarget == ClubReadingWithdrawalRetryTarget.Mutation -> "clubRemoveReadingRetry"
        phase == ClubReadingWithdrawalPhase.RetryableFailure && retryTarget == ClubReadingWithdrawalRetryTarget.Refresh -> "clubRemoveReadingRefresh"
        else -> "clubRemoveReadingConfirm"
    })
    val parameters = mapOf("bookTitle" to bookTitle, "clubName" to clubName)
    BackHandler(enabled = requiresExplicitResolution) {}
    BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None,
        topPadding = BookclubSpace.stackMd, bottomPadding = BookclubSpace.stackLg) {
        Text(copy.text("clubRemoveReadingTitle", parameters = parameters), style = BookclubThemeValues.type.headlineMedium,
            modifier = Modifier.semantics { heading() })
        Text(copy.text("clubRemoveReadingBody", parameters = parameters), style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant)
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            (1..2).forEach { variant -> Text(copy.text("clubRemoveReadingFacts", variant, parameters),
                style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurface) }
        }
        failureMessage?.let { BookclubNotice(it, isError = true) }
        if (phase != ClubReadingWithdrawalPhase.DeterministicFailure) BookclubButton(title,
            { scope.launch { if (retryTarget == ClubReadingWithdrawalRetryTarget.None) onConfirm() else onRetry() } },
            variant = BookclubButtonVariant.Danger, isLoading = isWorking, enabled = !isWorking,
            modifier = Modifier.semantics { contentDescription = title })
        BookclubButton(copy.cancelAction, onCancel, variant = BookclubButtonVariant.Text, size = BookclubButtonSize.Medium, enabled = !isWorking)
    }
}
