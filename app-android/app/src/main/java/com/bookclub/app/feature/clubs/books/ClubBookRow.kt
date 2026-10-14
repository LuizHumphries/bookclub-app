package com.bookclub.app.feature.clubs.books

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubBook
import com.bookclub.app.core.product.clubs.ClubReading
import com.bookclub.app.core.product.clubs.ClubSnapshot
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.feature.clubs.models.ClubCapabilities
import com.bookclub.app.feature.clubs.detail.models.ClubBookParticipationAction
import com.bookclub.app.feature.clubs.detail.models.ClubBookParticipationStatus
import com.bookclub.app.feature.sharedreading.clubBookParticipationPresentation
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubFlameMark
import com.bookclub.app.ui.components.BookclubStatusBadge
import com.bookclub.app.ui.components.BookclubStatusBadgeTone
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubLibraryCardMetric
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubBookRow(
    snapshot: ClubSnapshot,
    book: ClubBook,
    library: List<LibraryEntry>,
    capabilities: ClubCapabilities,
    isMutating: Boolean,
    counts: Map<String, Int>,
    leaderId: String?,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    modifier: Modifier = Modifier,
    isGrid: Boolean = false,
    onOpen: (() -> Unit)? = null,
) {
    val viewerRows = snapshot.readings.filter {
        it.clubMembershipId == snapshot.club.viewerMembership?.id && it.clubBookId == book.id
    }
    val active = viewerRows.firstOrNull(ClubReading::isOpen)
    val latest = viewerRows.maxByOrNull { it.startedAt.orEmpty() }
    val personalStatus = library.firstOrNull {
        it.book.source == book.book.source &&
            (it.book.id == book.book.id ||
                (!it.book.externalId.isNullOrBlank() && it.book.externalId == book.book.externalId))
    }?.status
    val participation = clubBookParticipationPresentation(book.state, active, latest, personalStatus)
    val badge = when (participation.status) {
        ClubBookParticipationStatus.Archived ->
            copy.text("clubArchivedBook", language) to BookclubStatusBadgeTone.Neutral
        ClubBookParticipationStatus.PastRead ->
            copy.text("clubReadingFinished", language) to BookclubStatusBadgeTone.Progress
        ClubBookParticipationStatus.Unavailable ->
            copy.text("clubBookStateUnavailable", language) to BookclubStatusBadgeTone.Neutral
        ClubBookParticipationStatus.Pending ->
            copy.text("sharedReadingPending", language) to BookclubStatusBadgeTone.Neutral
        ClubBookParticipationStatus.NotStarted ->
            copy.text("clubBookNotStarted", language) to BookclubStatusBadgeTone.Neutral
        ClubBookParticipationStatus.Reading ->
            copy.text("clubReadingNow", language) to BookclubStatusBadgeTone.Progress
        ClubBookParticipationStatus.Paused ->
            copy.text("clubReadingPaused", language) to BookclubStatusBadgeTone.Neutral
        ClubBookParticipationStatus.Read ->
            copy.text("clubReadingRead", language) to BookclubStatusBadgeTone.Primary
        ClubBookParticipationStatus.Abandoned ->
            copy.text("clubReadingAbandoned", language) to BookclubStatusBadgeTone.Neutral
        ClubBookParticipationStatus.Withdrawn ->
            copy.text("clubReadingWithdrawn", language) to BookclubStatusBadgeTone.Neutral
        ClubBookParticipationStatus.UnknownOutcome ->
            copy.text("clubReadingUnavailable", language) to BookclubStatusBadgeTone.Neutral
    }
    val readerCount = counts[book.id] ?: 0
    BookclubCard(
        modifier = modifier.then(if (leaderId == book.id) {
            Modifier.border(
                BookclubRadius.ghostBorder,
                BookclubThemeValues.colors.primary,
                RoundedCornerShape(BookclubRadius.card),
            )
        } else {
            Modifier
        }),
        onClick = onOpen ?: { actions.openDetail(AppRoute.ClubBook(snapshot.club.id, book.id)) },
        contentPadding = if (isGrid) BookclubLibraryCardMetric.cardInset else BookclubSpace.cardPadding,
        contentSpacing = if (isGrid) BookclubLibraryCardMetric.contentGap else BookclubSpace.stackMd,
    ) {
        if (isGrid) {
            BookclubCover(
                book.book.title,
                book.book.normalizedCoverUrl,
                modifier = Modifier.padding(horizontal = BookclubLibraryCardMetric.coverInlineInset),
                fillsWidth = true,
            )
            Column(verticalArrangement = Arrangement.spacedBy(BookclubLibraryCardMetric.metadataGap)) {
                Text(
                    book.book.title,
                    style = BookclubThemeValues.type.labelBold,
                    maxLines = BookclubLibraryCardMetric.titleLineCount,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    book.book.authorLine,
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                    maxLines = BookclubLibraryCardMetric.authorLineCount,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BookclubStatusBadge(badge.first, tone = badge.second)
                if (readerCount > 0) {
                    Text(
                        copy.text(
                            "clubReadingNowCount",
                            language,
                            variant = if (readerCount == 1) 1 else 2,
                            parameters = mapOf("count" to readerCount.toString()),
                        ),
                        style = BookclubThemeValues.type.labelSmall,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (leaderId == book.id) {
                BookclubFlameMark(copy.text("clubMostReaders", language))
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.Top) {
                BookclubCover(book.book.title, book.book.normalizedCoverUrl, width = BookclubCoverMetric.mediumWidth)
                Column(
                    Modifier.weight(1f).heightIn(min = BookclubCoverMetric.mediumWidth),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                        Text(book.book.title, style = BookclubThemeValues.type.headlineSmall)
                        Text(
                            book.book.authorLine,
                            style = BookclubThemeValues.type.labelSmall,
                            color = BookclubThemeValues.colors.onSurfaceVariant,
                            maxLines = 2,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = BookclubSpace.s1),
                        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BookclubStatusBadge(badge.first, tone = badge.second)
                        if (readerCount > 0) {
                            Text(
                                copy.text(
                                    "clubReadingNowCount",
                                    language,
                                    variant = if (readerCount == 1) 1 else 2,
                                    parameters = mapOf("count" to readerCount.toString()),
                                ),
                                style = BookclubThemeValues.type.labelSmall,
                                color = BookclubThemeValues.colors.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (leaderId == book.id) {
                    BookclubFlameMark(copy.text("clubMostReaders", language))
                }
            }
        }
        if (
            capabilities.canStartReading &&
            snapshot.club.readingMode == "free_choice" &&
            !isMutating
        ) {
            when (participation.action) {
                ClubBookParticipationAction.Start -> BookclubButton(
                    copy.text("clubStartReading", language),
                    onClick = { actions.showSheet(ProductSheet.ClubReadingSetup(snapshot.club.id, book.id)) },
                    variant = BookclubButtonVariant.Ghost,
                    size = BookclubButtonSize.Small,
                    fullWidth = false,
                )
                ClubBookParticipationAction.Resume -> if (latest != null) {
                    BookclubButton(
                        copy.text("clubResumeReading", language),
                        onClick = { actions.activateClubReading(snapshot.club.id, latest.id) },
                        variant = BookclubButtonVariant.Ghost,
                        size = BookclubButtonSize.Small,
                        fullWidth = false,
                    )
                }
                null -> Unit
            }
        }
    }
}
