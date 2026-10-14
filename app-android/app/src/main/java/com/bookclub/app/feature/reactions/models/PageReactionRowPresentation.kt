package com.bookclub.app.feature.reactions.models

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Public
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.bookclub.app.core.product.reactions.PageReactionContent
import com.bookclub.app.core.product.reactions.PageReactionMediaRequest
import com.bookclub.app.core.product.reactions.PageReactionRow
import com.bookclub.app.core.product.reactions.PageReactionTarget
import com.bookclub.app.core.product.reactions.PageReactionVisibility
import com.bookclub.app.ui.theme.BookclubAccent
import com.bookclub.app.ui.theme.BookclubThemeValues

internal fun pageReactionMediaSource(
    row: PageReactionRow,
    target: PageReactionTarget,
    loadMedia: suspend (PageReactionMediaRequest) -> ByteArray?,
): PageReactionMediaSource? {
    val content = row.content as? com.bookclub.app.core.product.reactions.PageReactionContent.Media ?: return null
    return PageReactionMediaSource.Protected(
        target = PageReactionMediaTarget(
            targetKey = target.key,
            reactionId = row.reactionId,
        ),
        isGif = content.kind == com.bookclub.app.core.product.reactions.PageReactionContent.Media.Kind.Gif,
        load = {
            loadMedia(
                PageReactionMediaRequest(
                    target = target,
                    bookPage = row.bookPage,
                    reactionId = row.reactionId,
                )
            )
        },
    )
}

internal fun pageReactionAudienceIcon(visibility: PageReactionVisibility): ImageVector = when (visibility) {
    PageReactionVisibility.AllClubs -> Icons.Outlined.Public
    PageReactionVisibility.Private -> Icons.Outlined.Lock
    PageReactionVisibility.Club -> Icons.Outlined.Groups
}

@Composable
internal fun pageReactionAudienceAccent(visibility: PageReactionVisibility): BookclubAccent = when (visibility) {
    PageReactionVisibility.AllClubs -> BookclubThemeValues.accents.moss
    PageReactionVisibility.Private -> BookclubThemeValues.accents.cobalt
    PageReactionVisibility.Club -> BookclubThemeValues.accents.amber
}
