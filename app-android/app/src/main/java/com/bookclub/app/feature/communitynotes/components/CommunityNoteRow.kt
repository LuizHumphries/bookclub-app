package com.bookclub.app.feature.communitynotes.components

import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.userbook.models.UserBookAnnotationKind
import com.bookclub.app.feature.communitynotes.models.CommunityNote
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubReviewMetric
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun CommunityNoteRow(
    note: CommunityNote,
    copy: BookclubCopy,
    onOpenReview: (CommunityNote) -> Unit,
    onReport: (CommunityNote) -> Unit,
    isFull: Boolean = false,
) {
    val text = note.text?.takeUnless { note.restricted }
    // A review in a list is a short, blurred-out preview that opens the whole text.
    val previews = !isFull && note.kind == UserBookAnnotationKind.REVIEW
    val isCut = previews && text != null && text.codePointCount(0, text.length) > BookclubReviewMetric.clubPreviewCharacters
    // Colour comes from the note itself (stable per id), never from who wrote it.
    val accent = BookclubThemeValues.accents.forKey(note.noteID)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(BookclubRadius.card))
            .background(if (text == null) BookclubThemeValues.colors.surfaceContainerLow else accent.messageFill)
            .padding(BookclubSpace.s2),
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        verticalAlignment = Alignment.Top,
    ) {
        // A reader's voice: a quote mark gives the note life without naming anyone.
        if (text != null) {
            Icon(
                imageVector = Icons.Outlined.FormatQuote,
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.medium),
                tint = accent.ink,
            )
        }
        if (text == null) {
            Text(
                copy.text("communityNotesRestricted"),
                modifier = Modifier.weight(1f).testTag("community-note.restricted.${note.noteID}"),
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .then(if (isCut) Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onOpenReview(note) } else Modifier),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
            ) {
                if (note.kind == UserBookAnnotationKind.REVIEW) {
                    Text(
                        copy.text("bookKindReview"),
                        style = BookclubThemeValues.type.labelSmall,
                        color = accent.ink,
                    )
                }
                SelectionContainer { Text(
                    if (isCut) text.substring(0, text.offsetByCodePoints(0, BookclubReviewMetric.clubPreviewCharacters)).trimEnd() else text,
                    modifier = Modifier
                        .testTag("community-note.${note.noteID}")
                        .then(if (isCut) Modifier.bottomFade(BookclubReviewMetric.previewFadeHeight) else Modifier),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurface,
                )
                }
                if (isCut) {
                    BookclubButton(
                        label = copy.text("bookViewMore"),
                        onClick = { onOpenReview(note) },
                        modifier = Modifier.testTag("community-note.view-more.${note.noteID}"),
                        variant = BookclubButtonVariant.Text,
                        size = BookclubButtonSize.Small,
                        fullWidth = false,
                    )
                }
            }
            if (!isFull) {
                val reportLabel = copy.text("safetyReportAction")
            Box(
                modifier = Modifier
                    .size(BookclubSpace.minimumTouchTarget)
                    .testTag("community-note.report.${note.noteID}")
                    .bookclubPress(
                        onClickLabel = copy.text("communityNotesReportHint"),
                        shape = RoundedCornerShape(BookclubRadius.pill),
                    ) { onReport(note) }
                    .semantics { contentDescription = reportLabel },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Flag,
                    contentDescription = null,
                    modifier = Modifier.size(BookclubIconSize.medium),
                    tint = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
            }
        }
    }
}

/** Fades the bottom edge of a cut-off preview out, hinting that more text follows. */
internal fun Modifier.bottomFade(height: androidx.compose.ui.unit.Dp): Modifier =
    this
        .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val fade = height.toPx().coerceAtMost(size.height)
            drawRect(
                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                    colors = listOf(androidx.compose.ui.graphics.Color.Black, androidx.compose.ui.graphics.Color.Transparent),
                    startY = size.height - fade,
                    endY = size.height,
                ),
                topLeft = androidx.compose.ui.geometry.Offset(0f, size.height - fade),
                size = androidx.compose.ui.geometry.Size(size.width, fade),
                blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
            )
        }
