package com.bookclub.app.feature.reactions.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.reactions.PageReactionContent
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun PageReactionContentView(
    content: com.bookclub.app.core.product.reactions.PageReactionContent?,
    restricted: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    owned: Boolean,
) {
    if (restricted || content == null) {
        Text(
            copy.text("reactionsContentRestricted", language),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
            textAlign = if (owned) androidx.compose.ui.text.style.TextAlign.End else androidx.compose.ui.text.style.TextAlign.Start,
        )
        return
    }
    when (content) {
        is com.bookclub.app.core.product.reactions.PageReactionContent.Text -> {
            Text(
                listOfNotNull(content.value, content.emoji).joinToString(" "),
                style = BookclubThemeValues.type.bodyLarge,
                textAlign = if (owned) androidx.compose.ui.text.style.TextAlign.End else androidx.compose.ui.text.style.TextAlign.Start,
            )
        }
        is com.bookclub.app.core.product.reactions.PageReactionContent.Emoji -> {
            Text(
                content.value,
                style = BookclubThemeValues.type.headlineLarge,
                textAlign = if (owned) androidx.compose.ui.text.style.TextAlign.End else androidx.compose.ui.text.style.TextAlign.Start,
            )
        }
    }
}
