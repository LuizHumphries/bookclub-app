package com.bookclub.app.feature.clubs.vault

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.userbook.AnnotationKind
import com.bookclub.app.core.product.safety.SafetyReportTarget
import com.bookclub.app.core.product.clubs.SharedClubBookEntry
import com.bookclub.app.feature.clubs.models.displayName
import com.bookclub.app.feature.clubs.invitations.models.formatClubRating
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.components.BookclubAvatar
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubStatusBadge
import com.bookclub.app.ui.components.BookclubStatusBadgeTone
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubVaultEntry(
    entry: SharedClubBookEntry,
    clubId: String,
    clubBookId: String,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    isViewer: Boolean,
    viewerRating: Double?,
    viewerTrackedPages: Int?,
    tab: String = AnnotationKind.NOTE,
    onOpenReview: ((String) -> Unit)? = null,
    fullReviewId: String? = null,
) {
    val reviewsTab = tab == AnnotationKind.REVIEW
    val name = entry.user.displayName(copy, language)
    val accent = BookclubThemeValues.accents.forKey(name)
    val displayedRating = if (isViewer) viewerRating else entry.rating
    val displayedTrackedPages = if (isViewer) viewerTrackedPages else entry.trackedPages
    BookclubCard(contentPadding = BookclubSpace.cardPadding) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubAvatar(name, null, entry.user.visibleImage, size = BookclubSpace.avatarDefault)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                Text(
                    name,
                    style = BookclubThemeValues.type.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                displayedTrackedPages?.let { trackedPages ->
                    Text(
                        copy.text("clubPages", language, parameters = mapOf("pages" to trackedPages.toString())),
                        style = BookclubThemeValues.type.labelSmall,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                }
            }
            when {
                displayedRating != null -> {
                    val rating = displayedRating
                    BookclubRatingMark(
                        rating,
                        copy.text(
                            "clubVaultRatingValue",
                            language,
                            parameters = mapOf("name" to name, "rating.formatted()" to formatClubRating(rating)),
                        ),
                    )
                }
                entry.visibleNotes.isEmpty() -> BookclubStatusBadge(
                    copy.text("clubVaultStillReading", language),
                    tone = BookclubStatusBadgeTone.Progress,
                )
                else -> NotesOnlyMark(copy.text("clubVaultNotesOnly", language))
            }
        }
        if (entry.notesRestricted) {
            BookclubNotice(copy.text("clubVaultNotesRestrictedNotice", language), false)
        }
        if (entry.annotations.isEmpty()) {
            if (!reviewsTab) entry.visibleNotes.forEach { ClubVaultNote(it, accent.messageFill to accent.ink) }
        } else {
            entry.visibleAnnotations
                .filter { it.isReview == reviewsTab && (fullReviewId == null || it.annotationId == fullReviewId) }
                .forEach { annotation ->
                ClubVaultNote(
                    text = requireNotNull(annotation.text),
                    colors = accent.messageFill to accent.ink,
                    clamps = reviewsTab && fullReviewId == null,
                    expandLabel = copy.text("bookViewMore", language),
                    onOpen = onOpenReview?.takeIf { reviewsTab }?.let { open -> { open(annotation.annotationId) } },
                    reportKey = annotation.annotationId.takeUnless { isViewer || fullReviewId != null },
                    reportLabel = copy.text("safetyReportNotesAction", language).takeUnless { isViewer || fullReviewId != null },
                    onReport = if (isViewer || fullReviewId != null) {
                        null
                    } else {
                        {
                            actions.reportSafetyConcern(
                                SafetyReportTarget.SharedNote(
                                    clubId = clubId,
                                    clubBookId = clubBookId,
                                    membershipId = entry.membershipId,
                                    annotationId = annotation.annotationId,
                                )
                            )
                        }
                    },
                )
            }
        }
    }
}
