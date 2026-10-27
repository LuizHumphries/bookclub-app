package com.bookclub.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.ui.theme.*

@Composable
internal fun BookclubViewModeToggle(mode: MutableState<BookclubViewMode>, gridLabel: String, listLabel: String) {
    val pill = RoundedCornerShape(BookclubRadius.pill)
    Row(Modifier.background(BookclubThemeValues.colors.surfaceContainerLow, pill).padding(BookclubRadius.hairline),
        horizontalArrangement = Arrangement.spacedBy(BookclubRadius.hairline)) {
        button(mode, BookclubViewMode.Grid, Icons.Outlined.GridView, gridLabel)
        button(mode, BookclubViewMode.List, Icons.AutoMirrored.Outlined.ViewList, listLabel)
    }
}

@Composable
private fun button(mode: MutableState<BookclubViewMode>, buttonMode: BookclubViewMode, icon: ImageVector, label: String) {
    val isSelected = mode.value == buttonMode
    val fill by animateColorAsState(if (isSelected) BookclubThemeValues.colors.primaryFixed else Color.Transparent,
        tween(BookclubMotion.fastMillis, easing = BookclubMotion.pressEasing), label = "view-mode-fill")
    val ink by animateColorAsState(if (isSelected) BookclubThemeValues.colors.onPrimaryFixedVariant else BookclubThemeValues.colors.onSurfaceVariant,
        tween(BookclubMotion.fastMillis, easing = BookclubMotion.pressEasing), label = "view-mode-ink")
    // Match the 44pt layout; native clickable expands hit testing to the 48dp minimum.
    Box(Modifier.size(BookclubSpace.tapTarget).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = { mode.value = buttonMode })
        .semantics { selected = isSelected }, contentAlignment = Alignment.Center) {
        Box(Modifier.size(BookclubSpace.tapTarget).background(fill, RoundedCornerShape(BookclubRadius.pill)), contentAlignment = Alignment.Center) {
            Icon(icon, label, Modifier.size(BookclubIconSize.medium), tint = ink)
        }
    }
}
