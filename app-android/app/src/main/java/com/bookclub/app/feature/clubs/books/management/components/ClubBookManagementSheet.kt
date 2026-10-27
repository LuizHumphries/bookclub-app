package com.bookclub.app.feature.clubs.books.management.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import com.bookclub.app.core.copy.*
import com.bookclub.app.feature.clubs.models.ClubBookPolicy
import com.bookclub.app.feature.clubs.books.management.models.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import kotlinx.coroutines.launch

@Composable
internal fun ClubBookManagementSheet(bookTitle: String, clubName: String, copy: BookclubCopy,
    intent: ClubBookManagementIntent?, phase: ClubBookManagementPhase, failure: ClubBookManagementFailure?,
    retryTarget: ClubBookManagementRetryTarget, canDismiss: Boolean, policy: ClubBookPolicy?, isPastRead: Boolean = false,
    canOfferArchiveAlternative: Boolean, onConfirm: suspend () -> Unit, onRetry: suspend () -> Unit,
    onArchiveAlternative: () -> Unit, onCancel: () -> Unit) {
    val scope = com.bookclub.app.ui.LocalBookclubTaskScope.current
    val isWorking = phase in setOf(ClubBookManagementPhase.Archiving, ClubBookManagementPhase.Unarchiving, ClubBookManagementPhase.Deleting, ClubBookManagementPhase.Refreshing)
    val parameters = mapOf("bookTitle" to bookTitle, "clubName" to clubName)
    val variant = when (intent) { ClubBookManagementIntent.Archive -> 1; ClubBookManagementIntent.Delete -> 2; ClubBookManagementIntent.Unarchive -> 3; null -> 4 }
    val pastDelete = isPastRead && intent == ClubBookManagementIntent.Delete
    val title = when { pastDelete -> copy.text("clubPastReadDeleteTitle", parameters = parameters); failure == ClubBookManagementFailure.InUse -> copy.text("clubBookInUseTitle", parameters = parameters); else -> copy.text("clubBookManagementTitle", variant, parameters) }
    val body = when { pastDelete -> copy.text("clubPastReadDeleteBody", parameters = parameters); failure == ClubBookManagementFailure.InUse -> copy.text("clubBookInUseBody"); else -> copy.text("clubBookManagementBody", variant, parameters) }
    val primaryTitle = copy.text(when {
        failure == ClubBookManagementFailure.InUse -> "clubBookArchiveAlternative"
        phase == ClubBookManagementPhase.Archiving -> "clubBookArchiveProgress"
        phase == ClubBookManagementPhase.Unarchiving -> "clubBookUnarchiveProgress"
        phase == ClubBookManagementPhase.Deleting -> "clubBookDeleteProgress"
        phase == ClubBookManagementPhase.Refreshing -> "clubBookRefreshProgress"
        phase == ClubBookManagementPhase.RetryableFailure && retryTarget == ClubBookManagementRetryTarget.Mutation -> "clubBookRetry"
        phase == ClubBookManagementPhase.RetryableFailure && retryTarget == ClubBookManagementRetryTarget.Refresh -> "clubBookRefreshAction"
        intent == ClubBookManagementIntent.Delete -> "clubBookDeleteConfirm"
        intent == ClubBookManagementIntent.Archive -> "clubBookArchiveConfirm"
        intent == ClubBookManagementIntent.Unarchive -> "clubBookUnarchiveAction"
        else -> "clubBookRetry"
    })
    BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None, topPadding = BookclubSpace.stackMd, bottomPadding = BookclubSpace.stackLg) {
        Text(title, style = BookclubThemeValues.type.headlineMedium)
        Text(body, style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
        if ((failure == null || failure == ClubBookManagementFailure.InUse) && !pastDelete) {
            val variants = when (intent) { ClubBookManagementIntent.Archive -> listOf(1, 2); ClubBookManagementIntent.Delete -> listOf(3, 4); ClubBookManagementIntent.Unarchive -> listOf(5); null -> emptyList() }
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                variants.forEach { Text(copy.text("clubBookManagementFacts", it, parameters), style = BookclubThemeValues.type.bodyMedium) }
            }
        }
        failure?.let { BookclubNotice(copy.clubBookManagementFailure(it, policy), true) }
        if (policy?.availableClubBooks != null && policy.maxAvailableClubBooks != null) Text(copy.text("clubBookCapacity", parameters = mapOf("available" to policy.availableClubBooks.toString(), "maximum" to policy.maxAvailableClubBooks.toString())), style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
        if (canOfferArchiveAlternative) BookclubButton(copy.text("clubBookArchiveAlternative"), onArchiveAlternative, enabled = !isWorking)
        else if (phase != ClubBookManagementPhase.DeterministicFailure || failure == ClubBookManagementFailure.InUse) BookclubButton(primaryTitle,
            { scope.launch { if (retryTarget == ClubBookManagementRetryTarget.None) onConfirm() else onRetry() } },
            variant = if (intent == ClubBookManagementIntent.Delete && failure != ClubBookManagementFailure.InUse) BookclubButtonVariant.Danger else BookclubButtonVariant.Solid,
            isLoading = isWorking, enabled = !isWorking)
        BookclubButton(copy.cancelAction, onCancel, variant = BookclubButtonVariant.Text, size = BookclubButtonSize.Medium, enabled = canDismiss)
    }
}
