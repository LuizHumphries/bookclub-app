package com.bookclub.app.feature.clubs.vault

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import com.bookclub.app.feature.communitynotes.bottomFade
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubDropdownMenuItem
import com.bookclub.app.ui.components.BookclubIconButton
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubReviewMetric
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubVaultReview(
    text: String,
    colors: Pair<Color, Color>?,
    reportKey: String? = null,
    reportLabel: String? = null,
    onReport: (() -> Unit)? = null,
    clamps: Boolean = false,
    expandLabel: String? = null,
    onOpen: (() -> Unit)? = null,
) {
    var menuOpen by remember(reportKey) { mutableStateOf(false) }
    var expanded by remember(text) { mutableStateOf(false) }
    val canClamp = clamps && text.length > BookclubReviewMetric.clubClampCharacters
    val previewing = onOpen != null
    val shownText = if (previewing && text.length > BookclubReviewMetric.clubPreviewCharacters) {
        text.take(BookclubReviewMetric.clubPreviewCharacters).trimEnd()
    } else {
        text
    }
    Row(
        modifier = Modifier.fillMaxWidth().background(
            colors?.first ?: BookclubThemeValues.colors.surfaceContainerHigh,
            RoundedCornerShape(BookclubRadius.reactionMessage),
        ).padding(BookclubSpace.stackSm),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
    ) {
        Icon(
            Icons.Outlined.FormatQuote,
            contentDescription = null,
            modifier = Modifier.size(BookclubIconSize.medium),
            tint = (colors?.second ?: BookclubThemeValues.colors.onSurfaceVariant).copy(alpha = 0.6f),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
        ) {
            Text(
                shownText,
                modifier = when {
                    previewing -> Modifier
                        .then(if (text.length > BookclubReviewMetric.clubPreviewCharacters) Modifier.bottomFade(BookclubReviewMetric.previewFadeHeight) else Modifier)
                        .clickable { onOpen?.invoke() }
                    canClamp && !expanded -> Modifier.clickable { expanded = true }
                    else -> Modifier
                },
                style = BookclubThemeValues.type.bodyLarge,
                color = colors?.second ?: BookclubThemeValues.colors.onSurface,
                maxLines = when {
                    previewing -> Int.MAX_VALUE
                    canClamp && !expanded -> BookclubReviewMetric.clubClampLines
                    else -> Int.MAX_VALUE
                },
                overflow = TextOverflow.Ellipsis,
            )
            if (canClamp && (previewing || !expanded) && expandLabel != null) {
                BookclubButton(
                    label = expandLabel,
                    onClick = { if (previewing) onOpen?.invoke() else expanded = true },
                    modifier = Modifier.testTag("club.review.view-more"),
                    variant = BookclubButtonVariant.Text,
                    size = BookclubButtonSize.Medium,
                    fullWidth = false,
                )
            }
        }
        if (onReport != null && reportLabel != null) {
            Box {
                BookclubIconButton(
                    icon = Icons.Outlined.MoreHoriz,
                    contentDescription = reportLabel,
                    onClick = { menuOpen = true },
                )
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    BookclubDropdownMenuItem(
                        label = reportLabel,
                        onClick = {
                            menuOpen = false
                            onReport()
                        },
                    )
                }
            }
        }
    }
}
