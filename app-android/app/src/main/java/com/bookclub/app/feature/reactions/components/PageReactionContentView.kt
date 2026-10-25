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
import androidx.compose.material.icons.outlined.Image as ImageIcon
import androidx.compose.material.icons.outlined.Movie as MovieIcon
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
import com.bookclub.app.feature.reactions.models.PageReactionMediaSource
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun PageReactionContentView(
    content: com.bookclub.app.core.product.reactions.PageReactionContent?,
    restricted: Boolean,
    mediaSource: PageReactionMediaSource?,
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
        is com.bookclub.app.core.product.reactions.PageReactionContent.Media -> {
            Column(
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                horizontalAlignment = if (owned) Alignment.End else Alignment.Start,
            ) {
                if (mediaSource != null) {
                    PageReactionMediaView(
                        source = mediaSource,
                        altText = content.altText,
                        loadingCopy = copy.text("reactionsMediaLoading", language),
                        errorCopy = copy.text("reactionsMediaLoadFailed", language),
                        retryCopy = copy.text("retryAction", language),
                        modifier = Modifier.fillMaxWidth(),
                        maxPreviewHeight = BookclubSpace.s6 * 6,
                    )
                } else {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = BookclubSpace.s6 * 3),
                        shape = RoundedCornerShape(BookclubRadius.small),
                        color = BookclubThemeValues.colors.surfaceContainer,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(BookclubSpace.s2),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                        ) {
                            Icon(
                                if (content.kind == com.bookclub.app.core.product.reactions.PageReactionContent.Media.Kind.Gif) {
                                    Icons.Outlined.MovieIcon
                                } else {
                                    Icons.Outlined.ImageIcon
                                },
                                contentDescription = null,
                                modifier = Modifier.size(BookclubIconSize.large),
                                tint = BookclubThemeValues.colors.primary,
                            )
                            Text(
                                content.altText,
                                style = BookclubThemeValues.type.bodyMedium,
                                color = BookclubThemeValues.colors.onSurfaceVariant,
                                textAlign = if (owned) androidx.compose.ui.text.style.TextAlign.End else androidx.compose.ui.text.style.TextAlign.Start,
                            )
                        }
                    }
                }
                content.text?.takeIf(String::isNotBlank)?.let {
                    Text(
                        it,
                        style = BookclubThemeValues.type.bodyMedium,
                        textAlign = if (owned) androidx.compose.ui.text.style.TextAlign.End else androidx.compose.ui.text.style.TextAlign.Start,
                    )
                }
            }
        }
    }
}
