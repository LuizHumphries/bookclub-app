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

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.bookclub.app.feature.clubs.vault.NotesOnlyMark
import com.bookclub.app.feature.clubs.vault.models.formatClubRating

@Composable
internal fun ClubVaultEntry(entry: APIClubBookShared, copy: BookclubCopy, isViewer: Boolean,
    viewerRating: Double?, viewerTrackedPages: Long?, reviewDisplay: ClubReviewDisplay = ClubReviewDisplay.Inline,
    onReport: (APIClubBookAnnotation) -> Unit) {
    val name = if (entry.user.isRestricted) copy.text("clubMemberRestrictedFallback") else entry.user.name ?: copy.text("clubMemberFallback")
    val accent = BookclubThemeValues.accents.forKey(name)
    val displayedRating = if (isViewer) viewerRating else entry.rating
    val displayedTrackedPages = if (isViewer) viewerTrackedPages else entry.trackedPages
    val reviewAnnotations = entry.annotations.filter { it.isReview && !it.notesRestricted && it.text != null && (reviewDisplay !is ClubReviewDisplay.Full || it.id == reviewDisplay.annotationID) }
    BookclubCard(contentPadding = BookclubSpace.cardPadding, contentSpacing = BookclubSpace.stackSm) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubAvatar(name, entry.user.avatarID, entry.user.avatarPreset.takeUnless { entry.user.isRestricted }, size = BookclubSpace.tapTarget)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                Text(name, style = BookclubThemeValues.type.bodyMedium.copy(fontWeight = FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
                displayedTrackedPages?.let { Text(copy.text("clubPages", parameters = mapOf("pages" to it.toString())), style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant) }
            }
            when {
                displayedRating != null -> BookclubRatingMark(displayedRating, copy.text("clubVaultRatingValue", parameters = mapOf("name" to name, "rating.formatted()" to formatClubRating(displayedRating))))
                entry.notes.isEmpty() -> BookclubStatusBadge(copy.text("clubVaultStillReading"), tone = BookclubStatusBadgeTone.Progress)
                else -> NotesOnlyMark(copy.text("clubVaultNotesOnly"))
            }
        }
        if (entry.notesRestricted) BookclubNotice(copy.text("clubVaultNotesRestrictedNotice"), false)
        reviewAnnotations.forEach { annotation ->
            val reports = !isViewer && !reviewDisplay.isFull
            ClubVaultReview(annotation.text.orEmpty(), accent, copy.text("bookViewMore"), reviewDisplay,
                copy.text("safetyReportNotesAction").takeIf { reports }, if (reports) ({ onReport(annotation) }) else null,
                reviewDisplay.openAction?.let { open -> { open(annotation) } })
        }
    }
}
