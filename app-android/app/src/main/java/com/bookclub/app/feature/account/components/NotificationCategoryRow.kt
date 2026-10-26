package com.bookclub.app.feature.account.components

import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.ui.components.BookclubSettingsRow

/**
 * One engagement-category switch row. The caller owns the state; this leaf only renders the value
 * and reports edits. [acceptsChange] is the master switch on and the engagement settings loaded:
 * edits outside that are dropped.
 */
@Composable
internal fun NotificationCategoryRow(
    title: String,
    isOn: Boolean,
    copy: BookclubCopy,
    notificationsEnabled: Boolean,
    acceptsChange: Boolean,
    interactionReady: Boolean,
    opacity: Float,
    onChange: (Boolean) -> Unit,
) {
    BookclubSettingsRow(
        title = title,
        modifier = Modifier.alpha(opacity),
        trailing = {
            Switch(
                checked = isOn,
                onCheckedChange = if (notificationsEnabled && interactionReady) {
                    { enabled -> if (acceptsChange) onChange(enabled) }
                } else null,
                enabled = interactionReady,
                modifier = Modifier.semantics {
                    contentDescription = title
                    stateDescription = copy.text(if (isOn) "notificationsOnValue" else "notificationsOffValue")
                    if (!notificationsEnabled) disabled()
                },
            )
        },
    )
}
