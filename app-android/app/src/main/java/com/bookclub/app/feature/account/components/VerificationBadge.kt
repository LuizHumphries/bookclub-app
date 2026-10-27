package com.bookclub.app.feature.account.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.ui.components.BookclubStatusBadge
import com.bookclub.app.ui.components.BookclubStatusBadgeTone

@Composable
internal fun VerificationBadge(
    isVerified: Boolean,
    copy: BookclubCopy,
) {
    BookclubStatusBadge(
        label = copy.text(if (isVerified) "accountEmailVerified" else "accountEmailUnverified"),
        tone = if (isVerified) BookclubStatusBadgeTone.Primary else BookclubStatusBadgeTone.Neutral,
        leadingIcon = if (isVerified) Icons.Filled.Verified else Icons.Outlined.MarkEmailUnread,
    )
}
