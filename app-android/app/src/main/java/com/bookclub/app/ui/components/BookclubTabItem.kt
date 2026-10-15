package com.bookclub.app.ui.components

import androidx.compose.ui.graphics.vector.ImageVector
import com.bookclub.app.app.AppTab

data class BookclubTabItem(
    val tab: AppTab,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector = icon,
)
