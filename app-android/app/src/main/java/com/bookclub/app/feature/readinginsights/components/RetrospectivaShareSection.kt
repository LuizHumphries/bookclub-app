package com.bookclub.app.feature.readinginsights.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.retrospectivaShareAction
import com.bookclub.app.core.copy.retrospectivaShareFailed
import com.bookclub.app.core.copy.retrospectivaShareIncludeIdentity
import com.bookclub.app.feature.readinginsights.models.RetrospectivaSnapshot
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubSpace

@Composable
internal fun RetrospectivaShareSection(
    snapshot: RetrospectivaSnapshot,
    includeIdentity: Boolean,
    identity: String?,
    isRendering: Boolean,
    shareFailed: Boolean,
    copy: BookclubCopy,
    onIncludeIdentityChange: (Boolean) -> Unit,
    onShare: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
        RetrospectivaShareCard(snapshot, if (includeIdentity) identity else null, copy)
        if (!identity.isNullOrEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth()
                    .toggleable(
                        value = includeIdentity,
                        role = Role.Switch,
                        onValueChange = onIncludeIdentityChange,
                    )
                    .testTag("retrospectiva.share.include-identity"),
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(copy.retrospectivaShareIncludeIdentity, modifier = Modifier.weight(1f))
                Switch(
                    checked = includeIdentity,
                    onCheckedChange = null,
                )
            }
        }
        if (shareFailed) BookclubNotice(copy.retrospectivaShareFailed, isError = true)
        BookclubButton(
            label = copy.retrospectivaShareAction,
            onClick = onShare,
            size = BookclubButtonSize.Medium,
            enabled = !isRendering,
            isLoading = isRendering,
            modifier = Modifier.testTag("retrospectiva.share.action"),
        )
    }
}
