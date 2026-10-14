package com.bookclub.app.feature.clubs.vault

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.StarHalf
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.feature.clubs.vault.models.vaultGradeColor

@Composable
internal fun RatingMark(rating: Double, accessibilityLabel: String) {
    Row(
        modifier = Modifier.clearAndSetSemantics { contentDescription = accessibilityLabel },
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.tightGap),
    ) {
        (1..5).forEach { star ->
            val fill = (rating - (star - 1)).coerceIn(0.0, 1.0)
            Icon(
                when {
                    fill >= 1.0 -> Icons.Filled.Star
                    fill >= 0.5 -> Icons.AutoMirrored.Filled.StarHalf
                    else -> Icons.Outlined.StarOutline
                },
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.small),
                tint = if (fill > 0.0) vaultGradeColor(star) else BookclubThemeValues.colors.outlineVariant,
            )
        }
    }
}
