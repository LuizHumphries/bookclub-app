package com.bookclub.app.feature.clubs.books.components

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
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.models.APIClubBook
import com.bookclub.app.feature.clubs.models.APIClubReading
import com.bookclub.app.feature.clubs.models.APIClub
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.clubs.books.models.ClubBookParticipationPresentation.Action
import com.bookclub.app.feature.clubs.books.models.ClubBookParticipationPresentation.Status
import com.bookclub.app.feature.clubs.books.models.ClubBookParticipationPresentation
import com.bookclub.app.feature.clubs.books.models.typedState
import com.bookclub.app.feature.userbook.models.ReadingStatus
import com.bookclub.app.ui.LocalNavigation
import com.bookclub.app.ui.theme.BookclubViewMode
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.RectangleShape
import com.bookclub.app.ui.components.rememberBookclubPressIndication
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
    club: APIClub, book: APIClubBook, readings: List<APIClubReading>, viewerStatus: ReadingStatus?, copy: BookclubCopy,
    canStartReading: Boolean, activeReaderCount: Int, isMostRead: Boolean, layout: BookclubViewMode = BookclubViewMode.List,
    onOpen: (() -> Unit)?, onStartReading: (APIClubBook) -> Unit, onResumeReading: (APIClubReading) -> Unit,
) {
    val navigate = LocalNavigation.current
    val viewerRows = readings.filter { it.clubMembershipId == club.viewerMembership?.id && it.clubBookId == book.id }
    val active = viewerRows.lastOrNull { it.outcome == null && it.isLifecycleActive }
    val latest = viewerRows.maxByOrNull { it.startedAt.orEmpty() }
    val participation = ClubBookParticipationPresentation.resolve(book.typedState, active, latest, viewerStatus)
    val resumableReading = latest?.takeIf { it.lifecycle == "suspended" && it.outcome == null }
    val isGrid = layout == BookclubViewMode.Grid
    val badge = when (participation.status) {
        Status.Archived ->
            copy.text("clubArchivedBook") to BookclubStatusBadgeTone.Neutral
        Status.PastRead ->
            copy.text("clubReadingFinished") to BookclubStatusBadgeTone.Progress
        Status.Unavailable ->
            copy.text("clubBookStateUnavailable") to BookclubStatusBadgeTone.Neutral
        Status.Pending ->
            copy.text("sharedReadingPending") to BookclubStatusBadgeTone.Neutral
        Status.NotStarted ->
            copy.text("clubBookNotStarted") to BookclubStatusBadgeTone.Neutral
        Status.Reading ->
            copy.text("clubReadingNow") to BookclubStatusBadgeTone.Progress
        Status.Paused ->
            copy.text("clubReadingPaused") to BookclubStatusBadgeTone.Neutral
        Status.Read ->
            copy.text("clubReadingRead") to BookclubStatusBadgeTone.Primary
        Status.Abandoned ->
            copy.text("clubReadingAbandoned") to BookclubStatusBadgeTone.Neutral
        Status.Withdrawn ->
            copy.text("clubReadingWithdrawn") to BookclubStatusBadgeTone.Neutral
        Status.UnknownOutcome ->
            copy.text("clubReadingUnavailable") to BookclubStatusBadgeTone.Neutral
    }
    val readerCount = activeReaderCount
    BookclubCard(
        modifier = Modifier.clickable(interactionSource = remember { MutableInteractionSource() },
            indication = rememberBookclubPressIndication(RectangleShape, null, null),
            onClick = onOpen ?: { navigate(AppRoute.ClubBook(club.id, book.id)) }),
        contentPadding = if (isGrid) BookclubLibraryCardMetric.cardInset else BookclubSpace.cardPadding,
        contentSpacing = if (isGrid) BookclubLibraryCardMetric.contentGap else BookclubSpace.stackMd,
    ) {
        if (isGrid) {
            BookclubCover(
                book.book.title,
                book.book.coverURL,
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
                    ClubBookSignal(
                        copy.text(
                            "clubReadingNowCount",
                            variant = if (readerCount == 1) 1 else 2,
                            parameters = mapOf("count" to readerCount.toString()),
                        ),
                        systemImage = "person.2", tint = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                }
            }
            if (isMostRead) {
                BookclubFlameMark(copy.text("clubMostReaders"))
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.Top) {
                BookclubCover(book.book.title, book.book.coverURL, width = BookclubCoverMetric.mediumWidth)
                Column(
                    Modifier.weight(1f).heightIn(min = BookclubCoverMetric.mediumWidth * BookclubCoverMetric.heightToWidthRatio),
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
                            ClubBookSignal(
                                copy.text(
                                    "clubReadingNowCount",
                                            variant = if (readerCount == 1) 1 else 2,
                                    parameters = mapOf("count" to readerCount.toString()),
                                ),
                                systemImage = "person.2", tint = BookclubThemeValues.colors.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (isMostRead) {
                    BookclubFlameMark(copy.text("clubMostReaders"))
                }
            }
        }
        if (canStartReading) {
            when (participation.action) {
                Action.Start -> BookclubButton(copy.text("clubStartReading"), { onStartReading(book) }, variant = BookclubButtonVariant.Ghost, size = BookclubButtonSize.Small, fullWidth = false)
                Action.Resume -> if (resumableReading != null) BookclubButton(copy.text("clubResumeReading"), { onResumeReading(resumableReading) }, variant = BookclubButtonVariant.Ghost, size = BookclubButtonSize.Small, fullWidth = false)
                null -> Unit
            }
        }
    }
}
