package com.bookclub.app.feature.clubs.detail.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.detail.models.ClubDetailSurfaceCapabilities
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

import com.bookclub.app.feature.clubs.lifecycle.models.*

@Composable
internal fun ClubLifecycleStatus(copy: BookclubCopy, loadError: String?, phase: ClubLifecyclePhase, failure: ClubLifecycleFailure?, isWorking: Boolean,
    onRefreshDetail: () -> Unit, onRetry: () -> Unit) {
    if (loadError != null) Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        BookclubNotice(loadError, true)
        BookclubButton(copy.text("clubLifecycleRefresh"), onRefreshDetail, variant = BookclubButtonVariant.Text, size = BookclubButtonSize.Medium)
    }
    val retry = when {
        phase == ClubLifecyclePhase.RetryableFailure && failure == ClubLifecycleFailure.Connectivity -> "clubLifecycleConnectivityFailed" to "clubLifecycleRetry"
        phase == ClubLifecyclePhase.RetryableFailure && failure == ClubLifecycleFailure.Refresh -> "clubLifecycleRefreshFailed" to "clubLifecycleRefresh"
        phase == ClubLifecyclePhase.DeterministicFailure -> "clubLifecycleFailed" to "clubLifecycleRetry"
        else -> null
    }
    when (phase) {
        ClubLifecyclePhase.Reopening -> BookclubNotice(copy.text("clubLifecycleReopening"), leading = BookclubNoticeLeading.Progress)
        ClubLifecyclePhase.Refreshing -> BookclubNotice(copy.text("clubLifecycleRefreshing"), leading = BookclubNoticeLeading.Progress)
        ClubLifecyclePhase.AccessChanged -> BookclubNotice(copy.text("clubLifecycleAccessChanged"), true)
        else -> Unit
    }
    retry?.let { (message, label) -> Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        BookclubNotice(copy.text(message), true)
        BookclubButton(copy.text(label), onRetry, variant = BookclubButtonVariant.Text, size = BookclubButtonSize.Medium, isLoading = isWorking)
    } }
}
