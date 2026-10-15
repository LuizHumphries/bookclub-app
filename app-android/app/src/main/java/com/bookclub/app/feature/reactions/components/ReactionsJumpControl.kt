package com.bookclub.app.feature.reactions.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.runtime.Composable

@Composable
internal fun ReactionsJumpControl(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    ReactionsUtilityControl(
        label = label,
        icon = Icons.Outlined.Search,
        enabled = enabled,
        onClick = onClick,
    )
}
