package com.bookclub.app.feature.clubs.lifecycle.leave.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.lifecycle.leave.models.*
import com.bookclub.app.ui.LocalBookclubTaskScope
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import kotlinx.coroutines.launch

@Composable
internal fun ClubLeaveSheet(clubName: String, copy: BookclubCopy, phase: ClubLeavePhase,
    failure: ClubLeaveFailure?, requiresExplicitResolution: Boolean, onConfirm: suspend () -> Unit,
    onRetry: suspend () -> Unit, onCancel: () -> Unit) {
    val scope = LocalBookclubTaskScope.current
    val isWorking = phase in setOf(ClubLeavePhase.Leaving, ClubLeavePhase.ConvergingClubList, ClubLeavePhase.Refreshing)
    val failureMessage = failure?.let { copy.text(when (it) {
        ClubLeaveFailure.Connectivity -> "clubLeaveConnectivityFailed"
        ClubLeaveFailure.ClubListConvergence -> "clubLeaveConvergenceRetry"
        ClubLeaveFailure.ClubStillPresent, ClubLeaveFailure.NotFound -> "clubLeaveStillPresent"
        ClubLeaveFailure.FullRefresh -> "clubLeaveRefreshFailed"
        ClubLeaveFailure.Forbidden, ClubLeaveFailure.MembershipNotActive -> "clubLeaveAccessChanged"
        ClubLeaveFailure.OwnershipRequired -> "clubLeaveOwnerRequired"
        ClubLeaveFailure.IdempotencyKeyReused -> "clubLeaveIdempotencyFailed"
        is ClubLeaveFailure.Unknown -> "clubLeaveUnknownFailure"
    }, parameters = if (it is ClubLeaveFailure.Unknown) mapOf("code" to it.code) else emptyMap()) }
    val retryIsAllowed = failure is ClubLeaveFailure.Unknown || failure in setOf(ClubLeaveFailure.Connectivity,
        ClubLeaveFailure.ClubListConvergence, ClubLeaveFailure.FullRefresh, ClubLeaveFailure.IdempotencyKeyReused)
    val title = copy.text(when {
        phase == ClubLeavePhase.Leaving -> "clubLeaveProgress"
        phase == ClubLeavePhase.ConvergingClubList -> "clubLeaveConverging"
        phase == ClubLeavePhase.Refreshing -> "clubLeaveRefreshing"
        failureMessage != null -> "clubLeaveRetry"
        else -> "clubLeaveAction"
    })
    val parameters = mapOf("name" to clubName)
    BackHandler(enabled = requiresExplicitResolution) {}
    BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None,
        topPadding = BookclubSpace.stackMd, bottomPadding = BookclubSpace.stackLg) {
        Text(copy.text("clubLeaveTitle", parameters = parameters), style = BookclubThemeValues.type.headlineMedium,
            modifier = Modifier.semantics { heading() })
        Text(copy.text("clubLeaveBody", parameters = parameters), style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant)
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
            (1..5).forEach { variant -> Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm), verticalAlignment = Alignment.Top) {
                Icon(Icons.Outlined.CheckCircle, null, Modifier.size(BookclubIconSize.medium), tint = BookclubThemeValues.colors.onSurface)
                Text(copy.text("clubLeaveFacts", variant, parameters), style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurface)
            } }
        }
        failureMessage?.let { BookclubNotice(it, isError = true) }
        BookclubButton(title, { scope.launch { if (retryIsAllowed) onRetry() else onConfirm() } },
            variant = BookclubButtonVariant.Danger, isLoading = isWorking,
            enabled = !isWorking && phase !in setOf(ClubLeavePhase.AccessChanged, ClubLeavePhase.OwnershipTransferRequired) && (failure == null || retryIsAllowed),
            modifier = Modifier.semantics { contentDescription = copy.text("clubLeaveAccessibility", parameters = parameters) })
        BookclubButton(copy.cancelAction, onCancel, variant = BookclubButtonVariant.Text, size = BookclubButtonSize.Medium, enabled = !isWorking)
    }
}
