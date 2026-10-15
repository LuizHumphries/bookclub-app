package com.bookclub.app.feature.streak

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** From-to page preview shown once the entered value is valid. */
@Composable
internal fun StreakDayLogPreviewCard(
    currentPage: Int,
    targetPage: Int,
    copy: ProductCopy,
    language: ProductLanguage,
) {
    val colors = BookclubThemeValues.colors
    val previewText = copy.text(
        "streakDayLogPreview", language,
        parameters = mapOf("from" to currentPage.toString(), "to" to targetPage.toString()),
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.tertiaryTint10, RoundedCornerShape(BookclubRadius.card))
            .padding(BookclubSpace.containerMargin)
            .testTag("home.streak.daylog.preview")
            .semantics(mergeDescendants = true) { contentDescription = previewText },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
    ) {
        listOf(
            Triple("streakDayLogPreviewNow", currentPage, false),
            Triple("streakDayLogModePage", targetPage, true),
        ).forEachIndexed { index, (key, value, emphasized) ->
            if (index == 1) {
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = colors.tertiary)
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(copy.text(key, language), style = BookclubThemeValues.type.labelSmall, color = colors.onSurfaceVariant)
                Text(
                    value.toString(),
                    style = BookclubThemeValues.type.headlineSmall,
                    color = if (emphasized) colors.tertiary else colors.onSurface,
                )
            }
        }
    }
}
