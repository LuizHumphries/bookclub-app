package com.bookclub.app.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
fun BookclubFlameMark(accessibilityLabel: String, modifier: Modifier = Modifier) {
    Icon(
        Icons.Filled.LocalFireDepartment,
        contentDescription = accessibilityLabel,
        modifier = modifier.size(BookclubIconSize.large),
        tint = BookclubThemeValues.colors.primary,
    )
}
