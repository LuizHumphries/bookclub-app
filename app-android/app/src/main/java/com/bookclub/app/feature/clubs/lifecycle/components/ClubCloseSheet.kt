package com.bookclub.app.feature.clubs.lifecycle.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.lifecycle.models.*
import com.bookclub.app.ui.LocalBookclubTaskScope
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import kotlinx.coroutines.launch

@Composable
internal fun ClubCloseSheet(clubName: String, copy: BookclubCopy, phase: ClubLifecyclePhase,
    failure: ClubLifecycleFailure?, onConfirm: suspend () -> Unit, onRetry: suspend () -> Unit, onCancel: () -> Unit) {
    val scope = LocalBookclubTaskScope.current
    val isWorking = phase == ClubLifecyclePhase.Closing || phase == ClubLifecyclePhase.Refreshing
    val failureMessage = if (phase !in setOf(ClubLifecyclePhase.RetryableFailure, ClubLifecyclePhase.DeterministicFailure)) null else copy.text(when (failure) {
        ClubLifecycleFailure.Connectivity -> "clubLifecycleConnectivityFailed"
        ClubLifecycleFailure.Refresh -> "clubLifecycleRefreshFailed"
        else -> "clubLifecycleFailed"
    })
    val title = when {
        isWorking -> copy.text(if (phase == ClubLifecyclePhase.Closing) "clubLifecycleClosing" else "clubLifecycleRefreshing")
        failureMessage != null -> copy.text("clubLifecycleRetry")
        else -> copy.text("clubCloseAction")
    }
    BackHandler(enabled = isWorking) {}
    BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None,
        topPadding = BookclubSpace.stackMd, bottomPadding = BookclubSpace.stackLg) {
        Text(copy.text("clubCloseTitle", parameters = mapOf("name" to clubName)), style = BookclubThemeValues.type.headlineMedium,
            modifier = Modifier.semantics { heading() })
        Text(copy.text("clubCloseBody", parameters = mapOf("name" to clubName)), style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant)
        failureMessage?.let { BookclubNotice(it, isError = true) }
        // Swift's label keeps its progress title beside the spinner; the standard
        // loading button hides its label, so retain this narrow label overlay.
        Box {
            BookclubButton(if (isWorking) "" else title,
                { scope.launch { if (failureMessage == null) onConfirm() else onRetry() } },
                variant = BookclubButtonVariant.Danger, enabled = !isWorking,
                modifier = Modifier.semantics { contentDescription = title })
            if (isWorking) Row(Modifier.align(Alignment.Center).clearAndSetSemantics {},
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(BookclubIconSize.medium), color = BookclubThemeValues.colors.onErrorContainer,
                    strokeWidth = BookclubRadius.ghostBorder)
                Text(title, style = BookclubThemeValues.type.labelBold, color = BookclubThemeValues.colors.onErrorContainer)
            }
        }
        BookclubButton(copy.cancelAction, onCancel, variant = BookclubButtonVariant.Text, size = BookclubButtonSize.Medium, enabled = !isWorking)
    }
}
