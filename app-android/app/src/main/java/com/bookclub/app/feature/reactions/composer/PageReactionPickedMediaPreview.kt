package com.bookclub.app.feature.reactions.composer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.reactions.components.PageReactionMediaView
import com.bookclub.app.feature.reactions.components.ReactionActionButton
import com.bookclub.app.feature.reactions.models.PageReactionMediaKind
import com.bookclub.app.feature.reactions.models.PageReactionMediaSource
import com.bookclub.app.feature.reactions.models.PickedPageReactionMedia
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun PageReactionPickedMediaPreview(
    media: PickedPageReactionMedia,
    altText: String,
    copy: ProductCopy,
    language: ProductLanguage,
    onRemove: () -> Unit,
    showRemoveAction: Boolean = true,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
    ) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = BookclubSpace.s6 * 3),
            shape = RoundedCornerShape(BookclubRadius.small),
            color = BookclubThemeValues.colors.surfaceContainer,
        ) {
            PageReactionMediaView(
                source = PageReactionMediaSource.Picked(
                    bytes = media.bytes,
                    isGif = media.kind == PageReactionMediaKind.Gif,
                ),
                altText = altText.ifBlank { copy.text("reactionsMediaAltText", language) },
                loadingCopy = copy.text("reactionsMediaLoading", language),
                errorCopy = copy.text("reactionsMediaLoadFailed", language),
                retryCopy = copy.text("retryAction", language),
                modifier = Modifier.fillMaxWidth(),
                maxPreviewHeight = BookclubSpace.s6 * 5,
            )
        }
        if (showRemoveAction) {
            ReactionActionButton(
                icon = Icons.Outlined.Delete,
                contentDescription = copy.text("reactionsRemoveMedia", language),
                onClick = onRemove,
                background = BookclubThemeValues.colors.surfaceContainer,
                tint = BookclubThemeValues.colors.error,
            )
        }
    }
}
