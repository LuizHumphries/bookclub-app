package com.bookclub.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.zIndex
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.Club
import com.bookclub.app.core.product.ClubBook
import com.bookclub.app.core.product.ClubReading
import com.bookclub.app.core.product.ClubSnapshot
import com.bookclub.app.core.product.LibraryEntry
import com.bookclub.app.ui.components.BookclubStatusBadge
import com.bookclub.app.ui.components.BookclubStatusBadgeTone
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.components.BookclubFlameMark
import com.bookclub.app.ui.components.BookclubSectionTitle
import com.bookclub.app.ui.theme.BookclubBookDeck
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubLibraryCardMetric
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.feature.sharedreading.ClubBookCollectionPresentation
import com.bookclub.app.feature.sharedreading.clubBookCollectionPresentation
import com.bookclub.app.feature.sharedreading.clubBookParticipationPresentation

@Composable
internal fun ClubBooksSection(
    snapshot: ClubSnapshot,
    library: List<LibraryEntry>,
    capabilities: ClubCapabilities,
    isMutating: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    val orderedBooks = snapshot.books.sortedBy {
        if (it.state == "available") 0 else if (it.state == "archived") 2 else if (it.state == "past_read") 3 else 1
    }
    val currentBooks = orderedBooks.filter { it.state != "past_read" }
    val pastBooks = orderedBooks.filter { it.state == "past_read" }
    val presentation = clubBookCollectionPresentation(currentBooks.size)

    if (orderedBooks.isEmpty()) {
        if (capabilities.canAddBook || capabilities.canAddPastRead) {
            BookclubEmptyState(
                title = copy.text("clubNoBooksTitle", language),
                body = copy.text("clubNoBooks", language),
                icon = Icons.Outlined.AutoStories,
                accent = BookclubThemeValues.accents.cobalt,
                action = copy.text("clubAddBookAction", language),
                onAction = { actions.showSheet(ProductSheet.ClubBookPicker(snapshot.club.id)) },
            )
        } else {
            // intentionally no CTA: read-only Club members cannot add a book.
            BookclubEmptyState(
                title = copy.text("clubNoBooksTitle", language),
                body = copy.text("clubNoBooks", language),
                icon = Icons.Outlined.AutoStories,
                accent = BookclubThemeValues.accents.cobalt,
            )
        }
        return
    }

    val latestByMember = latestOpenReadings(snapshot.readings)
    val counts = latestByMember.values.groupingBy(ClubReading::clubBookId).eachCount()
    val leaderId = counts.entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
        .firstOrNull()?.key

    if (currentBooks.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubSectionTitle(copy.text("clubAddBookMode", language))
            when (presentation) {
                ClubBookCollectionPresentation.Empty -> Unit
                ClubBookCollectionPresentation.Single -> ClubBookRowCard(
                    snapshot = snapshot,
                    book = currentBooks.first(),
                    library = library,
                    capabilities = capabilities,
                    isMutating = isMutating,
                    counts = counts,
                    leaderId = leaderId,
                    copy = copy,
                    language = language,
                    actions = actions,
                )
                ClubBookCollectionPresentation.Deck -> {
                    ClubBookDeckCard(
                        books = currentBooks,
                        totalBookCount = currentBooks.size,
                        copy = copy,
                        language = language,
                        onOpen = { actions.showSheet(ProductSheet.ClubBooks(snapshot.club.id)) },
                    )
                }
            }
        }
    }

    if (pastBooks.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubSectionTitle(
                title = copy.text("clubPastReadsTitle", language),
                count = pastBooks.size,
            )
            pastBooks.forEach { book ->
                ClubBookRowCard(
                    snapshot = snapshot,
                    book = book,
                    library = library,
                    capabilities = capabilities,
                    isMutating = isMutating,
                    counts = counts,
                    leaderId = leaderId,
                    copy = copy,
                    language = language,
                    actions = actions,
                )
            }
        }
    }
}

@Composable
internal fun ClubBookDeckCard(
    books: List<ClubBook>,
    totalBookCount: Int,
    copy: ProductCopy,
    language: ProductLanguage,
    onOpen: () -> Unit,
) {
    val title = copy.text("clubBooksTitle", language)
    val countLabel = copy.text(
        "clubBookCount",
        language,
        variant = if (totalBookCount == 1) 1 else 2,
        parameters = mapOf("count" to totalBookCount.toString()),
    )
    val actionLabel = copy.text("clubBookDrawerOpenAction", language)

    BookclubCard(
        modifier = Modifier.semantics {
            contentDescription = "$title, $countLabel"
        },
        onClick = onOpen,
        onClickLabel = actionLabel,
        contentPadding = BookclubSpace.zero,
        contentSpacing = BookclubSpace.zero,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(BookclubBookDeck.cardHeight)
                .clearAndSetSemantics {},
        ) {
            ClubBookDeckArtwork(books = books)

            ClubBookDeckArtwork(
                books = books,
                modifier = Modifier
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to Color.Transparent,
                                BookclubBookDeck.blendMaskMidStop to
                                    Color.Black.copy(alpha = BookclubBookDeck.blendMaskMidAlpha),
                                1f to Color.Black,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    }
                    .blur(BookclubBookDeck.blendBlurRadius),
            )

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(BookclubBookDeck.blendHeight)
                    .background(
                        Brush.verticalGradient(
                            0f to BookclubThemeValues.colors.surfaceContainerLowest.copy(alpha = 0f),
                            BookclubBookDeck.blendSurfaceSoftStop to
                                BookclubThemeValues.colors.surfaceContainerLowest.copy(
                                    alpha = BookclubBookDeck.blendSurfaceSoftAlpha
                                ),
                            BookclubBookDeck.blendSurfaceSolidStop to
                                BookclubThemeValues.colors.surfaceContainerLowest,
                            1f to BookclubThemeValues.colors.surfaceContainerLowest,
                        )
                    ),
            )

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = BookclubSpace.cardPadding)
                    .padding(bottom = BookclubSpace.stackMd),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    countLabel,
                    style = BookclubThemeValues.type.labelBold,
                    color = BookclubThemeValues.colors.onSurface,
                )
                Text(
                    actionLabel,
                    style = BookclubThemeValues.type.labelBold,
                    color = BookclubThemeValues.colors.primary,
                )
            }
        }
    }
}

@Composable
internal fun ClubBookDeckArtwork(
    books: List<ClubBook>,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(BookclubBookDeck.cardHeight),
        contentAlignment = Alignment.BottomCenter,
    ) {
        books.forEachIndexed { index, book ->
            BookclubCover(
                title = book.book.title,
                imageReference = book.book.normalizedCoverUrl,
                modifier = Modifier
                    .zIndex(BookclubBookDeck.zIndex(index, books.size))
                    .offset(x = BookclubBookDeck.horizontalOffset(index, books.size))
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(0.5f, 1f)
                        scaleX = BookclubBookDeck.scale(index, books.size)
                        scaleY = BookclubBookDeck.scale(index, books.size)
                        rotationZ = BookclubBookDeck.rotation(index, books.size)
                    },
                width = BookclubCoverMetric.largeWidth,
            )
        }
    }
}

@Composable
internal fun ClubBookRowCard(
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
