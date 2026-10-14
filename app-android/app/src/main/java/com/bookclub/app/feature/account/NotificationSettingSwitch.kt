package com.bookclub.app.feature.account

import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription

@Composable
internal fun NotificationSettingSwitch(
    title: String,
    checked: Boolean,
    enabled: Boolean,
    semanticallyEnabled: Boolean,
    checkedStateLabel: String,
    onCheckedChange: ((Boolean) -> Unit)?,
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        modifier = Modifier.semantics {
            contentDescription = title
            stateDescription = checkedStateLabel
            if (!semanticallyEnabled) disabled()
        },
    )
}
