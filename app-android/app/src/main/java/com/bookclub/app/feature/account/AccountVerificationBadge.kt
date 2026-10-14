package com.bookclub.app.feature.account

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Verified
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubStatusBadge
import com.bookclub.app.ui.components.BookclubStatusBadgeTone

@Composable
internal fun AccountVerificationBadge(
    verified: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
) {
    BookclubStatusBadge(
        label = copy.text(if (verified) "accountEmailVerified" else "accountEmailUnverified", language),
        tone = if (verified) BookclubStatusBadgeTone.Primary else BookclubStatusBadgeTone.Neutral,
        leadingIcon = if (verified) Icons.Filled.Verified else null,
    )
}
