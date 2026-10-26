package com.bookclub.app.feature.clubs.vault.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.vault.models.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.ui.draw.clip
import com.bookclub.app.feature.communitynotes.components.bottomFade

@Composable
internal fun ClubVaultReview(text: String, accent: BookclubAccent, viewMoreLabel: String, display: ClubReviewDisplay,
    reportLabel: String?, onReport: (() -> Unit)?, onOpen: (() -> Unit)?) {
    var isExpanded by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    val scalarCount = text.codePointCount(0, text.length)
    val isLong = scalarCount > BookclubReviewMetric.clubClampCharacters
    val isPreview = onOpen != null
    val isCut = isPreview && scalarCount > BookclubReviewMetric.clubPreviewCharacters
    val shownText = if (isCut) text.substring(0, text.offsetByCodePoints(0, BookclubReviewMetric.clubPreviewCharacters)).trimEnd() else text
    val lineLimit = when { isPreview -> BookclubReviewMetric.clubPreviewLines; display.isFull || isExpanded || !isLong -> Int.MAX_VALUE; else -> BookclubReviewMetric.clubClampLines }
    Column(Modifier.clip(RoundedCornerShape(BookclubRadius.reactionMessage)).background(accent.messageFill).padding(BookclubSpace.stackSm),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            Icon(Icons.Outlined.FormatQuote, null, Modifier.size(BookclubIconSize.medium), tint = accent.ink.copy(alpha = 0.6f))
            Text(shownText, Modifier.weight(1f).then(if (isCut) Modifier.bottomFade(BookclubReviewMetric.previewFadeHeight) else Modifier)
                .clickable(enabled = isPreview || isLong) { if (isPreview) onOpen?.invoke() else isExpanded = true },
                style = BookclubThemeValues.type.bodyLarge, color = accent.ink, maxLines = lineLimit)
            if (onReport != null && reportLabel != null) Box {
                BookclubIconButton(Icons.Outlined.MoreHoriz, reportLabel, { menuOpen = true })
                DropdownMenu(menuOpen, { menuOpen = false }) {
                    BookclubDropdownMenuItem(reportLabel, { menuOpen = false; onReport() })
                }
            }
        }
        if ((isPreview && isCut) || (!isPreview && isLong && !isExpanded && !display.isFull)) {
            BookclubButton(viewMoreLabel, { if (isPreview) onOpen?.invoke() else isExpanded = true }, modifier = Modifier.testTag("club.review.view-more"),
                variant = BookclubButtonVariant.Text, size = BookclubButtonSize.Small, fullWidth = false)
        }
    }
}
