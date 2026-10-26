package com.bookclub.app.feature.badges.components

import com.bookclub.app.feature.badges.*
import com.bookclub.app.feature.badges.models.*

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun BadgeCollectionCounter(earned: Int, total: Int, accessibilityLabel: String) {
    fun padded(value: Int): String {
        val text = value.toString()
        return if (text.length >= 2) text else "0$text"
    }

    Row(
        modifier = Modifier.clearAndSetSemantics { contentDescription = accessibilityLabel },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            padded(earned),
            style = BookclubThemeValues.type.headlineSmall.copy(fontFeatureSettings = "tnum"),
            color = BookclubThemeValues.colors.primary,
        )
        Text(
            "/",
            style = BookclubThemeValues.type.headlineSmall.copy(fontFeatureSettings = "tnum"),
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        Text(
            padded(total),
            style = BookclubThemeValues.type.headlineSmall.copy(fontFeatureSettings = "tnum"),
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
    }
}
