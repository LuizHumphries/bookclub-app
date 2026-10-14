package com.bookclub.app.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.ClubBook
import com.bookclub.app.core.product.ClubReading
import com.bookclub.app.core.product.ClubSnapshot
import com.bookclub.app.core.product.ReadingStatus
import com.bookclub.app.core.product.SharedReadingPoll
import com.bookclub.app.core.product.SharedReadingRound
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubCoverPlaceholder
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.components.BookclubDropdownMenuItem
import com.bookclub.app.ui.components.BookclubIconButton
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.components.bookclubSelectable
import com.bookclub.app.ui.theme.BookclubSelection
import com.bookclub.app.ui.theme.BookclubSelectedBook
import com.bookclub.app.ui.theme.BookclubAccent
import com.bookclub.app.ui.theme.BookclubMotion
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

internal data class ClubBookParticipationPresentation(
    val status: ClubBookParticipationStatus,
    val action: ClubBookParticipationAction?,
)

internal enum class ClubBookCollectionPresentation { Empty, Single, Deck }

internal sealed interface SharedReadingClubBooksPresentation {
    data object Loading : SharedReadingClubBooksPresentation
    data class Selected(val roundId: String, val clubBookId: String) : SharedReadingClubBooksPresentation
    data class Voting(val pollId: String) : SharedReadingClubBooksPresentation
    data object ManagerSelection : SharedReadingClubBooksPresentation
    data object MemberWaiting : SharedReadingClubBooksPresentation
    data object Unavailable : SharedReadingClubBooksPresentation
}

internal fun currentSharedReadingRound(rounds: List<SharedReadingRound>): SharedReadingRound? =
    rounds.firstOrNull { it.state == "active" }
        ?: rounds.firstOrNull { it.state == "scheduled" }
        ?: rounds.firstOrNull { it.state !in setOf("active", "scheduled", "finalized") }

internal fun openSharedReadingPoll(polls: List<SharedReadingPoll>): SharedReadingPoll? =
    polls.firstOrNull { it.state == "open" }

internal fun sharedReadingClubBooksPresentation(
    rounds: List<SharedReadingRound>,
    polls: List<SharedReadingPoll>,
    canManage: Boolean,
    hasLoaded: Boolean,
    isLoading: Boolean,
    hasError: Boolean,
): SharedReadingClubBooksPresentation {
    currentSharedReadingRound(rounds)?.let {
        return SharedReadingClubBooksPresentation.Selected(it.id, it.clubBookId)
    }
    openSharedReadingPoll(polls)?.let {
        return SharedReadingClubBooksPresentation.Voting(it.id)
    }
    if (!hasLoaded && isLoading) return SharedReadingClubBooksPresentation.Loading
    if (!hasLoaded || hasError) return SharedReadingClubBooksPresentation.Unavailable
    return if (canManage) {
        SharedReadingClubBooksPresentation.ManagerSelection
    } else {
        SharedReadingClubBooksPresentation.MemberWaiting
    }
}

internal fun clubBookCollectionPresentation(bookCount: Int): ClubBookCollectionPresentation =
    when {
        bookCount < 1 -> ClubBookCollectionPresentation.Empty
        bookCount == 1 -> ClubBookCollectionPresentation.Single
        else -> ClubBookCollectionPresentation.Deck
    }

internal fun clubBookParticipationPresentation(
    bookState: String,
    activeReading: ClubReading?,
    latestReading: ClubReading?,
    personalStatus: ReadingStatus?,
): ClubBookParticipationPresentation {
    if (bookState == "archived") {
        return ClubBookParticipationPresentation(ClubBookParticipationStatus.Archived, null)
    }
    if (bookState == "past_read") {
        return ClubBookParticipationPresentation(ClubBookParticipationStatus.PastRead, null)
    }
    if (bookState != "available") {
        return ClubBookParticipationPresentation(ClubBookParticipationStatus.Unavailable, null)
    }
    if (activeReading != null) {
        return ClubBookParticipationPresentation(
            if (personalStatus == ReadingStatus.Paused) {
                ClubBookParticipationStatus.Paused
            } else {
                ClubBookParticipationStatus.Reading
            },
            null,
        )
    }
    if (latestReading == null) {
        return ClubBookParticipationPresentation(
            ClubBookParticipationStatus.NotStarted,
            ClubBookParticipationAction.Start,
        )
    }
    val status = when (latestReading.outcome) {
        null -> when (latestReading.lifecycle) {
            "suspended" -> return ClubBookParticipationPresentation(
                ClubBookParticipationStatus.Paused,
                ClubBookParticipationAction.Resume,
            )
            "pending" -> return ClubBookParticipationPresentation(
                ClubBookParticipationStatus.Pending,
                null,
            )
            else -> if (personalStatus == ReadingStatus.Paused) {
                ClubBookParticipationStatus.Paused
            } else {
                ClubBookParticipationStatus.Reading
            }
        }
        "read" -> ClubBookParticipationStatus.Read
        "abandoned" -> ClubBookParticipationStatus.Abandoned
        "withdrawn" -> ClubBookParticipationStatus.Withdrawn
        else -> ClubBookParticipationStatus.UnknownOutcome
    }
    return ClubBookParticipationPresentation(status, null)
}

@Composable
internal fun SharedReadingClubBooksSection(
    snapshot: ClubSnapshot,
    rounds: List<SharedReadingRound>,
    polls: List<SharedReadingPoll>,
    hasLoaded: Boolean,
    isLoading: Boolean,
    error: String?,
    canManage: Boolean,
    canVote: Boolean,
    isMutating: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    canAddBook: Boolean,
    onAddBook: () -> Unit,
    onChooseManual: () -> Unit,
    onChooseRandom: () -> Unit,
    onStartPoll: () -> Unit,
    onOpenPendingParticipantSelection: (SharedReadingRound) -> Unit,
) {
    val currentRound = currentSharedReadingRound(rounds)
    val openPoll = openSharedReadingPoll(polls)
    val retainedBookIds = rounds.mapTo(mutableSetOf(), SharedReadingRound::clubBookId)
    val eligibleBookCount = snapshot.books.count {
        it.state == "available" && it.id !in retainedBookIds
    }
    val presentation = sharedReadingClubBooksPresentation(
        rounds = rounds,
        polls = polls,
        canManage = canManage,
        hasLoaded = hasLoaded,
        isLoading = isLoading,
        hasError = error != null,
    )

    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        if (error != null && presentation != SharedReadingClubBooksPresentation.Unavailable) {
            BookclubNotice(error, true)
        }

        when (presentation) {
            SharedReadingClubBooksPresentation.Loading ->
                SharedReadingBooksLoadingCard(copy.text("sharedReadingLoading", language))

            is SharedReadingClubBooksPresentation.Selected -> {
                val round = currentRound?.takeIf { it.id == presentation.roundId }
                if (round == null) {
                    SharedReadingUnavailableState(error, copy, language) {
                        actions.loadSharedReadingRounds(snapshot.club.id)
                    }
                } else {
                    SharedReadingSelectedBookCard(
                        snapshot = snapshot,
                        round = round,
                        copy = copy,
                        language = language,
                        onOpenDetails = {
                            if (canVote &&
                                sharedReadingRoundNeedsParticipantSelection(
                                    round,
                                    snapshot.club.viewerMembership?.id,
                                )
                            ) {
                                onOpenPendingParticipantSelection(round)
                            } else {
                                actions.openDetail(AppRoute.ClubBook(snapshot.club.id, round.clubBookId))
                            }
                        },
                        onViewBooks = {
                            actions.showSheet(ProductSheet.ClubBooks(snapshot.club.id))
                        },
                    )
                    if (canManage && round.state in setOf("active", "scheduled")) {
                        BookclubButton(
                            label = copy.text("sharedReadingManage", language),
                            onClick = { actions.openDetail(AppRoute.SharedReading(snapshot.club.id)) },
                            variant = BookclubButtonVariant.Ghost,
                            size = BookclubButtonSize.Medium,
                            leadingIcon = Icons.Outlined.AutoStories,
                        )
                    }
                    openPoll?.let { poll ->
                        SharedReadingPollCard(
                            poll = poll,
                            books = snapshot.books,
                            canManage = canManage,
                            canVote = canVote,
                            isMutating = isMutating,
                            copy = copy,
                            language = language,
                            onChooseManual = onChooseManual,
                            onVote = { bookId ->
                                actions.castSharedReadingPollVote(snapshot.club.id, poll.id, bookId)
                            },
                            onCancel = {
                                actions.cancelSharedReadingPoll(snapshot.club.id, poll.id)
                            },
                        )
                    }
                }
            }

            is SharedReadingClubBooksPresentation.Voting -> {
                val poll = openPoll?.takeIf { it.id == presentation.pollId }
                if (poll == null) {
                    SharedReadingUnavailableState(error, copy, language) {
                        actions.loadSharedReadingRounds(snapshot.club.id)
                    }
                } else {
                    SharedReadingPollCard(
                        poll = poll,
                        books = snapshot.books,
                        canManage = canManage,
                        canVote = canVote,
                        isMutating = isMutating,
                        copy = copy,
                        language = language,
                        onChooseManual = onChooseManual,
                        onVote = { bookId ->
                            actions.castSharedReadingPollVote(snapshot.club.id, poll.id, bookId)
                        },
                        onCancel = {
                            actions.cancelSharedReadingPoll(snapshot.club.id, poll.id)
                        },
                    )
                }
            }

            SharedReadingClubBooksPresentation.ManagerSelection ->
                if (eligibleBookCount == 0) {
                    SharedReadingSelectBookCard(
                        canAddBook = canAddBook,
                        isMutating = isMutating,
                        copy = copy,
                        language = language,
                        onAddBook = onAddBook,
                    )
                } else {
                    SharedReadingManagerSelectionCard(
                        eligibleBookCount = eligibleBookCount,
                        isMutating = isMutating,
                        copy = copy,
                        language = language,
                        onChooseManual = onChooseManual,
                        onChooseRandom = onChooseRandom,
                        onStartPoll = onStartPoll,
                    )
                }

            SharedReadingClubBooksPresentation.MemberWaiting ->
                SharedReadingWaitingCard(copy, language)

            SharedReadingClubBooksPresentation.Unavailable ->
                SharedReadingUnavailableState(error, copy, language) {
                    actions.loadSharedReadingRounds(snapshot.club.id)
                }
        }
    }
}

@Composable
internal fun SharedReadingUnavailableState(
    error: String?,
    copy: ProductCopy,
    language: ProductLanguage,
    onRetry: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        BookclubNotice(error ?: copy.text("sharedReadingStateUnavailable", language), true)
        BookclubButton(
            copy.text("clubRetry", language),
            onClick = onRetry,
            variant = BookclubButtonVariant.Tonal,
            size = BookclubButtonSize.Medium,
        )
    }
}

@Composable
internal fun SharedReadingSelectBookCard(
    canAddBook: Boolean,
    isMutating: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onAddBook: () -> Unit,
) {
    SelectionSurface {
        Column(
            Modifier.padding(BookclubSpace.cardPaddingLg),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                Text(
                    copy.text("sharedReadingSelectBook", language),
                    style = BookclubThemeValues.type.headlineMedium,
                )
                Text(
                    copy.text("sharedReadingNoEligibleBooks", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
            if (canAddBook) {
                BookclubButton(
                    label = copy.text("clubAddBookAction", language),
                    onClick = onAddBook,
                    enabled = !isMutating,
                    isLoading = isMutating,
                    size = BookclubButtonSize.Medium,
                    leadingIcon = Icons.Outlined.Add,
                )
            }
        }
    }
}

@Composable
internal fun SharedReadingSelectedBookCard(
    snapshot: ClubSnapshot,
    round: SharedReadingRound,
    copy: ProductCopy,
    language: ProductLanguage,
    onOpenDetails: () -> Unit,
    onViewBooks: () -> Unit,
) {
    val book = snapshot.books.firstOrNull { it.id == round.clubBookId }
    val title = book?.book?.title ?: copy.text("sharedReadingBookFallback", language)
    val accessibilityLayout = LocalDensity.current.fontScale >= BookclubLayout.accessibilityStackFontScale
    val stateLabel: String?
    val timingLabel: String
    when (round.state) {
        "active" -> {
            stateLabel = null
            timingLabel = copy.text(
                "sharedReadingDeadline",
                language,
                parameters = mapOf("date" to formatSharedDate(round.deadlineAt, language)),
            )
        }
        "scheduled" -> {
            stateLabel = copy.text("sharedReadingScheduledBook", language)
            timingLabel = copy.text(
                "sharedReadingScheduledFor",
                language,
                parameters = mapOf("date" to formatSharedDate(round.startsAt, language)),
            )
        }
        else -> {
            stateLabel = copy.text("sharedReadingStateUnavailable", language)
            timingLabel = copy.text("sharedReadingStateUnavailable", language)
        }
    }
    val bookCountLabel = copy.text(
        "clubBookCount",
        language,
        variant = if (snapshot.books.size == 1) 1 else 2,
        parameters = mapOf("count" to snapshot.books.size.toString()),
    )
    val viewAllLabel = copy.text("sharedReadingViewAllBooks", language)
    val viewerHasPendingSelection = sharedReadingRoundNeedsParticipantSelection(
        round,
        snapshot.club.viewerMembership?.id,
    )
    val bodyLabel = copy.text(
        if (viewerHasPendingSelection) "sharedReadingPendingBodyLabel" else "sharedReadingClubBookBodyLabel",
        language,
        parameters = mapOf("title" to title),
    )
    val bodyHint = copy.text(
        if (viewerHasPendingSelection) "sharedReadingPendingBodyHint" else "sharedReadingClubBookBodyHint",
        language,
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
                        copy.text("sharedReadingPendingHint", language)
                    } else null,
                    titleMaxLines = Int.MAX_VALUE,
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
                        copy.text("sharedReadingPendingHint", language)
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

@Composable
internal fun SharedReadingBlendedCover(book: ClubBook?, modifier: Modifier = Modifier) {
    val surface = BookclubThemeValues.colors.surfaceContainerLowest
    BoxWithConstraints(modifier.clipToBounds().clearAndSetSemantics {}) {
        val coverWidth = maxWidth * BookclubSelectedBook.coverWidthFraction
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .width(coverWidth)
                .fillMaxHeight()
                .drawWithContent {
                    drawContent()
                    drawRect(
                        Brush.horizontalGradient(
                            BookclubLayout.transparentAlpha to surface,
                            BookclubSelectedBook.leadingFadeSoftFraction to
                                surface.copy(alpha = BookclubSelectedBook.leadingFadeSoftAlpha),
                            BookclubSelectedBook.leadingFadeClearFraction to Color.Transparent,
                        )
                    )
                    drawRect(
                        Brush.verticalGradient(
                            BookclubSelectedBook.bottomFadeStartFraction to Color.Transparent,
                            BookclubLayout.fullAlpha to surface,
                        )
                    )
                },
        ) {
            if (book == null) {
                Box(Modifier.fillMaxSize().background(BookclubThemeValues.colors.surfaceContainerHigh))
            } else {
                BookclubCover(
                    title = book.book.title,
                    imageReference = book.book.normalizedCoverUrl,
                    modifier = Modifier.wrapContentHeight(Alignment.Top, unbounded = true),
                    width = coverWidth,
                    showsChrome = false,
                )
            }
        }
    }
}

@Composable
internal fun SharedReadingSelectedBookDetails(
    modifier: Modifier,
    title: String,
    author: String?,
    stateLabel: String?,
    timingLabel: String,
    pendingHint: String? = null,
    titleMaxLines: Int = 3,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
        stateLabel?.let {
            Text(it, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
        }
        Text(
            title,
            style = BookclubThemeValues.type.headlineLarge,
            color = BookclubThemeValues.colors.onSurface,
            maxLines = titleMaxLines,
            overflow = TextOverflow.Ellipsis,
        )
        author?.takeIf(String::isNotBlank)?.let {
            Text(
                it,
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(timingLabel, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
        pendingHint?.let {
            Text(it, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.primary)
        }
    }
}

@Composable
internal fun SharedReadingManagerSelectionCard(
    eligibleBookCount: Int,
    isMutating: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onChooseManual: () -> Unit,
    onChooseRandom: () -> Unit,
    onStartPoll: () -> Unit,
) {
    SelectionSurface {
        Column(Modifier.padding(BookclubSpace.cardPaddingLg), verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                Text(copy.text("sharedReadingManagerPrompt", language), style = BookclubThemeValues.type.headlineMedium)
                Text(copy.text("sharedReadingManagerBody", language), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
            }
            if (eligibleBookCount == 0) {
                Text(copy.text("sharedReadingNoEligibleBooks", language), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
            }
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                SharedReadingManagerAction(copy.text("sharedReadingChooseManual", language), copy.text("sharedReadingManualHint", language), SelectionGlyph.Book, BookclubThemeValues.accents.cobalt, eligibleBookCount > 0 && !isMutating, onChooseManual)
                SharedReadingManagerAction(copy.text("sharedReadingChooseRandom", language), copy.text("sharedReadingRandomHint", language), SelectionGlyph.Shuffle, BookclubThemeValues.accents.amber, eligibleBookCount > 0 && !isMutating, onChooseRandom)
                SharedReadingManagerAction(copy.text("sharedReadingStartPoll", language), copy.text("sharedReadingPollHint", language), SelectionGlyph.Ballot, BookclubThemeValues.accents.moss, eligibleBookCount >= 2 && !isMutating, onStartPoll)
            }
        }
    }
}

@Composable
internal fun SharedReadingManagerAction(title: String, detail: String, glyph: SelectionGlyph, accent: BookclubAccent, enabled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(BookclubRadius.card)
    Row(
        Modifier.fillMaxWidth().heightIn(min = BookclubSelection.rowHeight)
            .background(BookclubThemeValues.colors.surfaceContainerLow, shape)
            .bookclubPress(enabled = enabled, shape = shape, onClick = onClick)
            .padding(BookclubSpace.stackSm),
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm), verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(BookclubSpace.minimumTouchTarget).background(accent.fill, CircleShape), contentAlignment = Alignment.Center) {
            SelectionIcon(glyph, accent.ink)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
            Text(title, style = BookclubThemeValues.type.labelBold)
            Text(detail, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
        }
        Box(Modifier.size(BookclubSpace.s4).background(accent.fill, CircleShape), contentAlignment = Alignment.Center) {
            SelectionIcon(SelectionGlyph.Arrow, accent.ink, Modifier.size(BookclubIconSize.small))
        }
    }
}

@Composable
internal fun SharedReadingPollCard(
    poll: SharedReadingPoll,
    books: List<ClubBook>,
    canManage: Boolean,
    canVote: Boolean,
    isMutating: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onChooseManual: () -> Unit,
    onVote: (String) -> Unit,
    onCancel: () -> Unit,
) {
    val booksById = books.associateBy(ClubBook::id)
    var menuOpen by remember(poll.id) { mutableStateOf(false) }
    BookclubCard(contentPadding = BookclubSpace.cardPaddingLg) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
            ) {
                Text(copy.text("sharedReadingPollTitle", language), style = BookclubThemeValues.type.headlineSmall)
                Text(
                    copy.text("sharedReadingPollBody", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
            Text(
                sharedReadingVoteCount(copy, language, poll.totalVotes),
                style = BookclubThemeValues.type.labelSmall,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
            if (canManage) {
                Box {
                    BookclubIconButton(icon = Icons.Outlined.MoreHoriz, contentDescription = copy.text("clubMoreActions", language), enabled = !isMutating, onClick = { menuOpen = true })
                    DropdownMenu(menuOpen, onDismissRequest = { menuOpen = false }) {
                        BookclubDropdownMenuItem(label = copy.text("sharedReadingChooseManual", language), onClick = { menuOpen = false; onChooseManual() })
                        BookclubDropdownMenuItem(label = copy.text("sharedReadingCancelPoll", language), destructive = true, onClick = { menuOpen = false; onCancel() })
                    }
                }
            }
        }

        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            poll.options.forEach { option ->
                val book = booksById[option.clubBookId]
                val isSelected = poll.viewerVoteClubBookId == option.clubBookId
                val foreground = if (isSelected) {
                    BookclubThemeValues.colors.onPrimaryFixedVariant
                } else {
                    BookclubThemeValues.colors.onSurface
                }
                val optionShape = RoundedCornerShape(BookclubRadius.input)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { selected = isSelected }
                        .bookclubSelectable(
                            selected = isSelected,
                            role = Role.RadioButton,
                            enabled = canVote && !isMutating && !isSelected,
                            shape = optionShape,
                            onClick = { onVote(option.clubBookId) },
                        ),
                    shape = optionShape,
                    color = if (isSelected) {
                        BookclubThemeValues.colors.primaryFixed
                    } else {
                        BookclubThemeValues.colors.surfaceContainerLow
                    },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = BookclubSpace.minimumTouchTarget)
                            .padding(BookclubSpace.stackSm),
                        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (book == null) {
                            BookclubCoverPlaceholder(width = BookclubCoverMetric.smallWidth)
                        } else {
                            BookclubCover(
                                book.book.title,
                                book.book.normalizedCoverUrl,
                                width = BookclubCoverMetric.smallWidth,
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                        ) {
                            Text(
                                book?.book?.title ?: copy.text("sharedReadingBookFallback", language),
                                style = BookclubThemeValues.type.labelBold,
                                color = foreground,
                            )
                            Text(
                                sharedReadingVoteCount(copy, language, option.voteCount),
                                style = BookclubThemeValues.type.labelSmall,
                                color = foreground,
                            )
                        }
                        if (isSelected) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = foreground,
                                    modifier = Modifier.size(BookclubIconSize.medium),
                                )
                                Text(
                                    copy.text("sharedReadingPollYourVote", language),
                                    style = BookclubThemeValues.type.labelSmall,
                                    color = foreground,
                                )
                            }
                        } else {
                            SelectionIcon(SelectionGlyph.Radio, BookclubThemeValues.colors.outlineVariant)
                        }
                    }
                }
            }
        }


    }
}

internal fun sharedReadingVoteCount(
    copy: ProductCopy,
    language: ProductLanguage,
    count: Int,
): String = copy.text(
    "sharedReadingPollVoteCount",
    language,
    variant = if (count == 1) 1 else 2,
    parameters = mapOf("count" to count.toString()),
)

@Composable
internal fun SharedReadingWaitingCard(
    copy: ProductCopy,
    language: ProductLanguage,
    allowsMotion: Boolean = true,
) {
    val transition = rememberInfiniteTransition(label = "shared-reading-waiting")
    val rotation by transition.animateFloat(
        initialValue = BookclubLayout.transparentAlpha,
        targetValue = BookclubMotion.waitingHalfTurn,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = BookclubMotion.waitingMillis,
                easing = BookclubMotion.pressEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shared-reading-hourglass",
    )
    BookclubCard(contentPadding = BookclubSpace.cardPaddingLg) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(BookclubSpace.controlHeightMd)
                    .background(BookclubThemeValues.colors.primaryTint10, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.HourglassBottom,
                    contentDescription = null,
                    modifier = Modifier
                        .size(BookclubIconSize.extraLarge)
                        .graphicsLayer { rotationZ = if (allowsMotion) rotation else 0f },
                    tint = BookclubThemeValues.colors.primary,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
            ) {
                Text(copy.text("sharedReadingWaitingTitle", language), style = BookclubThemeValues.type.headlineSmall)
                Text(
                    copy.text("sharedReadingWaitingBody", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun SharedReadingPollSetupDialog(
    books: List<ClubBook>, isMutating: Boolean, copy: ProductCopy, language: ProductLanguage,
    error: String? = null, onConfirm: (List<String>) -> Unit, onDismiss: () -> Unit,
) {
    val candidates = sharedReadingPollCandidates(books)
    SharedReadingSelectionSheet(
        copy, language, isMutating, onDismiss,
        footer = {
            BookclubButton(copy.text("sharedReadingPollOpenAction", language), enabled = candidates.size >= 2 && !isMutating, isLoading = isMutating, onClick = { onConfirm(candidates.map(ClubBook::id)) })
        },
    ) {
        SharedReadingPollSetupContent(candidates, copy, language, error)
    }
}

@Composable
internal fun SharedReadingPollSetupContent(candidates: List<ClubBook>, copy: ProductCopy, language: ProductLanguage, error: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            Text(copy.text("sharedReadingPollSetupTitle", language), style = BookclubThemeValues.type.headlineLarge, modifier = Modifier.semantics { heading() })
            Text(copy.text("sharedReadingPollSetupBody", language), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
        }
        if (error != null) BookclubNotice(error, true)
        if (candidates.size < 2) BookclubNotice(copy.text("sharedReadingPollNeedsBooks", language), false)
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            candidates.forEach { SharedReadingBookOption(it) }
        }
    }
}
