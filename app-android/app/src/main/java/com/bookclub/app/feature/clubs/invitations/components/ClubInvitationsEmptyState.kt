package com.bookclub.app.feature.clubs.invitations.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.runtime.Composable
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.theme.BookclubThemeValues

/** Empty invitations screen. `onRetry` is present for the failure variants and absent for the plain empty list. */
@Composable
internal fun ClubInvitationsEmptyState(
    title: String,
    message: String,
    retryLabel: String,
    onRetry: (() -> Unit)?,
) {
    BookclubEmptyState(
        title,
        message,
        Icons.Outlined.Email,
        accent = BookclubThemeValues.accents.lagoon,
        action = if (onRetry != null) retryLabel else null,
        onAction = onRetry,
    )
}
