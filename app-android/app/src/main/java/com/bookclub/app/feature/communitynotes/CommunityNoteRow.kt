package com.bookclub.app.feature.communitynotes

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
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.userbook.AnnotationKind
import com.bookclub.app.core.product.communitynotes.CommunityNote
import com.bookclub.app.core.product.safety.SafetyReportTarget
import com.bookclub.app.app.BookclubActions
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
    bookId: String,
    note: CommunityNote,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    allowsReport: Boolean,
    onOpenReview: (CommunityNote) -> Unit = {},
    full: Boolean = false,
) {
    val text = note.text?.takeUnless { note.restricted }
    // A review in a list is a short, blurred-out preview that opens the whole text.
    val previews = !full && note.kind == AnnotationKind.REVIEW
    val isCut = previews && text != null && text.length > BookclubReviewMetric.clubPreviewCharacters
    // Colour comes from the note itself (stable per id), never from who wrote it.
    val accent = BookclubThemeValues.accents.forKey(note.noteId)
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
                copy.text("communityNotesRestricted", language),
                modifier = Modifier.weight(1f).testTag("community-note.restricted.${note.noteId}"),
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        } else {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
            ) {
                if (note.kind == AnnotationKind.REVIEW) {
                    Text(
                        copy.text("bookKindReview", language),
                        style = BookclubThemeValues.type.labelSmall,
                        color = accent.ink,
                    )
                }
                Text(
                    if (isCut) text.take(BookclubReviewMetric.clubPreviewCharacters).trimEnd() else text,
                    modifier = Modifier
                        .testTag("community-note.${note.noteId}")
                        .then(if (isCut) Modifier.bottomFade(BookclubReviewMetric.previewFadeHeight).clickable { onOpenReview(note) } else Modifier),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurface,
                )
                if (isCut) {
                    BookclubButton(
                        label = copy.text("bookViewMore", language),
                        onClick = { onOpenReview(note) },
                        modifier = Modifier.testTag("community-note.view-more.${note.noteId}"),
                        variant = BookclubButtonVariant.Text,
                        size = BookclubButtonSize.Medium,
                        fullWidth = false,
                    )
                }
            }
            if (allowsReport && !full) {
            val reportLabel = copy.text("safetyReportAction", language)
            Box(
                modifier = Modifier
                    .size(BookclubSpace.minimumTouchTarget)
                    .testTag("community-note.report.${note.noteId}")
                    .bookclubPress(
                        onClickLabel = copy.text("communityNotesReportHint", language),
                        shape = RoundedCornerShape(BookclubRadius.pill),
                    ) { actions.reportSafetyConcern(SafetyReportTarget.CommunityNote(bookId, note.noteId)) }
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
