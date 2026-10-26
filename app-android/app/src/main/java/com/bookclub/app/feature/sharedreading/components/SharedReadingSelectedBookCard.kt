package com.bookclub.app.feature.sharedreading.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.models.APIClubBook
import com.bookclub.app.feature.clubs.services.contract.SharedReadingRoundState
import com.bookclub.app.feature.clubs.services.contract.APISharedReadingRound
import com.bookclub.app.feature.sharedreading.models.formatSharedDate
import com.bookclub.app.feature.sharedreading.models.sharedReadingRoundNeedsParticipantSelection
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubSelectedBook
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun SharedReadingSelectedBookCard(
    round: APISharedReadingRound,
    book: APIClubBook?,
    totalBookCount: Int,
    copy: BookclubCopy,
    showsPendingParticipantAction: Boolean = false,
    onOpenBook: (String) -> Unit,
    onOpenPendingParticipantSelection: () -> Unit,
    onViewBooks: () -> Unit,
) {
    val title = book?.book?.title ?: copy.text("sharedReadingBookFallback")
    val accessibilityLayout = LocalDensity.current.fontScale >= BookclubLayout.accessibilityStackFontScale
    val stateLabel: String?
    val timingLabel: String
    when (round.state) {
        SharedReadingRoundState.Active -> {
            stateLabel = null
            timingLabel = copy.text(
                "sharedReadingDeadline",
                parameters = mapOf("date" to formatSharedDate(round.deadlineAt, copy.language)),
            )
        }
        SharedReadingRoundState.Scheduled -> {
            stateLabel = copy.text("sharedReadingScheduledBook")
            timingLabel = copy.text(
                "sharedReadingScheduledFor",
                parameters = mapOf("date" to formatSharedDate(round.startsAt, copy.language)),
            )
        }
        else -> {
            stateLabel = copy.text("sharedReadingStateUnavailable")
            timingLabel = copy.text("sharedReadingStateUnavailable")
        }
    }
    val bookCountLabel = copy.text(
        "clubBookCount",
        variant = if (totalBookCount == 1) 1 else 2,
        parameters = mapOf("count" to totalBookCount.toString()),
    )
    val viewAllLabel = copy.text("sharedReadingViewAllBooks")
    val viewerHasPendingSelection = showsPendingParticipantAction
    val onOpenDetails = { if (showsPendingParticipantAction) onOpenPendingParticipantSelection() else onOpenBook(round.clubBookId) }
    val bodyLabel = copy.text(
        if (viewerHasPendingSelection) "sharedReadingPendingBodyLabel" else "sharedReadingClubBookBodyLabel",
        parameters = mapOf("title" to title),
    )
    val bodyHint = copy.text(
        if (viewerHasPendingSelection) "sharedReadingPendingBodyHint" else "sharedReadingClubBookBodyHint",
    )

    BookclubCard(
        contentPadding = BookclubSpace.zero,
        contentSpacing = BookclubSpace.zero,
    ) {
        if (accessibilityLayout) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {
                        contentDescription = bodyLabel
                    }
                    .bookclubPress(
                        onClickLabel = bodyHint,
                        onClick = onOpenDetails,
                    ),
            ) {
                SharedReadingSelectedBookDetails(
                    modifier = Modifier.fillMaxWidth().padding(
                        horizontal = BookclubSpace.cardPaddingLg,
                        vertical = BookclubSpace.cardPadding,
                    ),
                    title = title,
                    author = book?.book?.authorLine,
                    stateLabel = stateLabel,
                    timingLabel = timingLabel,
                    pendingHint = if (viewerHasPendingSelection) {
                        copy.text("sharedReadingPendingHint")
                    } else null,
                    titleLineLimit = null,
                )
                SharedReadingBlendedCover(
                    book = book,
                    modifier = Modifier.fillMaxWidth().height(BookclubSelectedBook.accessibleCoverHeight),
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {
                        contentDescription = bodyLabel
                    }
                    .bookclubPress(
                        onClickLabel = bodyHint,
                        onClick = onOpenDetails,
                    ),
            ) {
                SharedReadingBlendedCover(book, Modifier.matchParentSize())
                SharedReadingSelectedBookDetails(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.CenterStart)
                        .padding(
                            start = BookclubSpace.cardPaddingLg,
                            top = BookclubSpace.cardPadding,
                            end = BookclubSelectedBook.textTrailingInset,
                            bottom = BookclubSpace.cardPadding,
                        ),
                    title = title,
                    author = book?.book?.authorLine,
                    stateLabel = stateLabel,
                    timingLabel = timingLabel,
                    pendingHint = if (viewerHasPendingSelection) {
                        copy.text("sharedReadingPendingHint")
                    } else null,
                )
            }
        }

        BookclubDivider()
        val footerModifier = Modifier
            .fillMaxWidth()
            .heightIn(min = BookclubSpace.minimumTouchTarget)
            .bookclubPress(onClick = onViewBooks)
            .semantics(mergeDescendants = true) {
                contentDescription = "$viewAllLabel, $bookCountLabel"
            }
        if (accessibilityLayout) {
            Column(
                modifier = footerModifier.padding(
                    horizontal = BookclubSpace.cardPaddingLg,
                    vertical = BookclubSpace.s1,
                ),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
            ) {
                Text(
                    bookCountLabel,
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
                Text(
                    viewAllLabel,
                    style = BookclubThemeValues.type.labelBold,
                    color = BookclubThemeValues.colors.primary,
                )
            }
        } else {
            Row(
                modifier = footerModifier.padding(
                    horizontal = BookclubSpace.cardPaddingLg,
                    vertical = BookclubSpace.s1,
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
            ) {
                Text(
                    bookCountLabel,
                    modifier = Modifier.weight(1f),
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
                Text(
                    viewAllLabel,
                    style = BookclubThemeValues.type.labelBold,
                    color = BookclubThemeValues.colors.primary,
                )
            }
        }
    }
}
