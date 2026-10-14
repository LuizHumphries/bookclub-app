package com.bookclub.app.feature.reactions.composer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.reactions.models.PickedPageReactionMedia
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun PageReactionDraftMediaSummary(
    altText: String,
    caption: String?,
    media: PickedPageReactionMedia?,
    copy: ProductCopy,
    language: ProductLanguage,
) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
        media?.let {
            PageReactionPickedMediaPreview(
                media = it,
                altText = altText,
                copy = copy,
                language = language,
                onRemove = {},
                showRemoveAction = false,
            )
        }
        caption?.takeIf(String::isNotBlank)?.let {
            Text(it, style = BookclubThemeValues.type.bodyMedium)
        }
        Text(
            copy.text("reactionsMediaAltText", language),
            style = BookclubThemeValues.type.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        Text(altText, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
    }
}
