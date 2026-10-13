package com.bookclub.app.ui

import com.bookclub.app.ui.components.BookclubSkeletonCircle
import com.bookclub.app.ui.components.BookclubSkeletonCover
import com.bookclub.app.ui.components.BookclubSkeletonLine
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.StarHalf
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.Club
import com.bookclub.app.core.product.ClubReading
import com.bookclub.app.core.product.ReadingStatus
import com.bookclub.app.core.product.SharedClubBookEntry
import com.bookclub.app.core.product.SafetyReportTarget
import com.bookclub.app.ui.components.BookclubAvatar
import com.bookclub.app.ui.components.BookclubBackHeader
import com.bookclub.app.ui.components.BookclubStatusBadge
import com.bookclub.app.ui.components.BookclubStatusBadgeTone
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubDropdownMenuItem
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.components.BookclubIconButton
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.components.BookclubProgressDial
import com.bookclub.app.ui.components.BookclubRating
import com.bookclub.app.ui.components.BookclubSectionTitle
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.core.product.AnnotationKind
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubReviewMetric
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.PageBackdrop
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import kotlin.math.roundToInt
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

@Composable
fun ClubVaultScreen(
    clubId: String,
    clubBookId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[clubId]
    val book = snapshot?.books?.firstOrNull { it.id == clubBookId }
    val key = "$clubId:$clubBookId"
    val shared = state.product.clubs.sharedEntries[key]
    LaunchedEffect(clubId, clubBookId, snapshot?.club?.readingMode) {
        actions.loadClub(clubId, false)
        actions.loadSharedClubBook(clubId, clubBookId)
        if (snapshot?.club?.readingMode == "shared_reading") {
            actions.loadSharedReadingRounds(clubId)
        }
    }
    if (book == null) {
        BookclubPage(
            flow = BookclubPageFlow.Page,
            backdrop = PageBackdrop.None,
        ) {
            BookclubBackHeader(copy.text("backAction", language), actions.closeDetail)
            if (clubId in state.product.clubs.loadingClubIds || (snapshot == null && state.product.clubs.detailErrors[clubId] == null)) {
                ClubVaultLoadingState(copy.text("clubVaultLoading", language))
            } else {
                BookclubEmptyState(
                    copy.text("clubLoadFailedTitle", language),
                    copy.text("clubLoadFailed", language),
                    Icons.Outlined.AutoStories,
                    accent = BookclubThemeValues.accents.lagoon,
                    action = copy.text("clubRetry", language),
                    onAction = { actions.loadClub(clubId, true) },
                )
            }
        }
        return
    }
    val local = state.product.library.entries.firstOrNull {
        (it.book.source == book.book.source && it.book.id == book.book.id) ||
            (it.book.source == book.book.source &&
                !it.book.externalId.isNullOrBlank() &&
                it.book.externalId == book.book.externalId)
    }
    var noteEditorRequested by remember(clubId, clubBookId, local?.id) { mutableStateOf(false) }
    var vaultTab by remember(clubId, clubBookId) { mutableStateOf(AnnotationKind.NOTE) }
    var allEntriesOpen by remember(clubId, clubBookId) { mutableStateOf(false) }
    var requestedKind by remember(clubId, clubBookId, local?.id) { mutableStateOf(AnnotationKind.NOTE) }
    val audienceOptionsLoaded = local?.id?.let {
        state.product.library.annotationAudienceOptions.containsKey(it)
    } == true
    val audienceOptionsLoading = local?.id?.let {
        it in state.product.library.annotationAudienceLoadingIds
    } == true
    LaunchedEffect(
        noteEditorRequested,
        local?.id,
        local?.userBook?.annotations,
        audienceOptionsLoaded,
        audienceOptionsLoading,
        state.product.clubs.isLoadingList,
        state.product.clubs.summaries.size,
    ) {
        val entry = local ?: return@LaunchedEffect
        if (!noteEditorRequested || entry.userBook.annotations == null) return@LaunchedEffect
        if (!audienceOptionsLoaded && !audienceOptionsLoading &&
            !(state.product.clubs.isLoadingList && state.product.clubs.summaries.isEmpty())
        ) {
            actions.loadAnnotationAudienceOptions(entry.id, false)
            return@LaunchedEffect
        }
        if (audienceOptionsLoaded && !audienceOptionsLoading) {
            noteEditorRequested = false
            val existingReview = entry.reviewAnnotation
            actions.showSheet(
                if (requestedKind == AnnotationKind.REVIEW && existingReview != null) {
                    ProductSheet.NoteEditor(
                        entry.id, clubId, clubBookId,
                        kind = AnnotationKind.REVIEW,
                        editingAnnotationId = existingReview.annotationId,
                        initialText = existingReview.text.orEmpty(),
                    )
                } else {
                    ProductSheet.NoteEditor(entry.id, clubId, clubBookId, kind = requestedKind)
                },
            )
        }
    }
    val viewerReading = if (book.state == "past_read") {
        null
    } else {
        snapshot.readings.filter {
            it.clubMembershipId == snapshot.club.viewerMembership?.id && it.clubBookId == clubBookId && it.isOpen
        }.maxByOrNull { it.startedAt.orEmpty() }
    }
    val viewerPendingReading = if (book.state == "past_read") {
        null
    } else {
        snapshot.readings.firstOrNull {
            it.clubMembershipId == snapshot.club.viewerMembership?.id &&
                it.clubBookId == clubBookId &&
                it.isPending &&
                it.outcome == null
        }
    }
    val needsSharedReadingSelection = snapshot.club.readingMode == "shared_reading" &&
        snapshot.club.state == "open" &&
        snapshot.club.viewerMembership?.state == "active" &&
        viewerPendingReading != null
    // An accepted ClubReading is already linked to a server-side personal record.
    // Until that record is present in the local projection, page editing could
    // create a second unlinked reading from this vault.
    val needsLibraryHydration = viewerReading != null && local?.currentRecord == null
    val libraryProjectionUnavailable = local == null && (
        state.product.library.isInitialLoad ||
            state.product.library.isLoading ||
            state.product.library.libraryLoadFailed
        )
    val libraryAddKey = book.book.externalId
    val isAddingToLibrary = state.product.library.addingExternalBookId == libraryAddKey
    val canManage = clubCapabilities(snapshot).canManageBooks
    var menuOpen by remember(clubId, clubBookId) { mutableStateOf(false) }
    val viewerMembershipId = snapshot.club.viewerMembership?.id
    val viewerTrackedPages = viewerReading?.trackedPages

    BookclubPage(
        flow = BookclubPageFlow.Page,
        backdrop = PageBackdrop.None,
        isRefreshing = (clubId in state.product.clubs.loadingClubIds ||
            key in state.product.clubs.sharedLoadingKeys) && shared != null,
        onRefresh = {
            actions.loadClub(clubId, true)
            actions.loadSharedClubBook(clubId, clubBookId)
        },
    ) {
        BookclubBackHeader(
            copy.text("backAction", language),
            actions.closeDetail,
            trailing = if (canManage && book.state in setOf("available", "archived", "past_read")) {
                {
                    Box {
                        BookclubIconButton(
                            icon = Icons.Outlined.MoreHoriz,
                            contentDescription = copy.text("clubMoreActions", language),
                            onClick = { menuOpen = true },
                            enabled = !state.product.clubs.isMutating,
                        )
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            if (book.state == "available") {
                                if (snapshot.club.readingMode != "shared_reading") {
                                    BookclubDropdownMenuItem(
                                        label = copy.text("clubBookFinishAction", language),
                                        onClick = {
                                            menuOpen = false
                                            actions.showSheet(ProductSheet.ClubBookManagement(clubId, clubBookId, "finish"))
                                        },
                                    )
                                    BookclubDropdownMenuItem(
                                        label = copy.text("clubBookGraceAction", language),
                                        onClick = {
                                            menuOpen = false
                                            actions.showSheet(ProductSheet.ClubBookManagement(clubId, clubBookId, "grace"))
                                        },
                                    )
                                }
                                BookclubDropdownMenuItem(
                                    label = copy.text("clubBookArchiveAction", language),
                                    onClick = {
                                        menuOpen = false
                                        actions.showSheet(ProductSheet.ClubBookManagement(clubId, clubBookId, "archive"))
                                    },
                                )
                            } else {
                                BookclubDropdownMenuItem(
                                    label = copy.text("clubBookUnarchiveAction", language),
                                    onClick = {
                                        menuOpen = false
                                        actions.showSheet(ProductSheet.ClubBookManagement(clubId, clubBookId, "unarchive"))
                                    },
                                )
                            }
                            BookclubDropdownMenuItem(
                                label = copy.text("clubBookDeleteAction", language),
                                icon = Icons.Outlined.Delete,
                                destructive = true,
                                onClick = {
                                    menuOpen = false
                                    actions.showSheet(ProductSheet.ClubBookManagement(clubId, clubBookId, "delete"))
                                },
                            )
                        }
                    }
                }
            } else null,
        )

        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackLg)) {
            Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd), verticalAlignment = Alignment.Top) {
                BookclubCover(book.book.title, book.book.normalizedCoverUrl, width = BookclubCoverMetric.heroWidth)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                    Text(book.book.title, style = BookclubThemeValues.type.headlineMedium)
                    Text(
                        book.book.authorLine,
                        style = BookclubThemeValues.type.bodyMedium,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                    if (book.state == "archived") BookclubStatusBadge(copy.text("clubArchivedBook", language))
                    else if (book.state == "past_read") BookclubStatusBadge(
                        copy.text("clubReadingFinished", language),
                        tone = BookclubStatusBadgeTone.Progress,
                    )
                    else if (book.state != "available") BookclubStatusBadge(copy.text("clubBookStateUnavailable", language))
                }
            }

            // Everything the reader can do with this book is one group, so it stacks on
            // the component rhythm rather than the page-section rhythm that separates the
            // header, the verdict, and the vault. Hierarchy stays in the variants: at most
            // one solid action leads and its alternative sits directly beneath it.
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                if (needsSharedReadingSelection) {
                    BookclubButton(
                        copy.text("sharedReadingLinkProgress", language),
                        onClick = { actions.openDetail(AppRoute.SharedReading(clubId)) },
                        variant = BookclubButtonVariant.Solid,
                        size = BookclubButtonSize.Large,
                    )
                }

                if (libraryProjectionUnavailable) {
                    if (state.product.library.isInitialLoad || state.product.library.isLoading) {
                        Text(
                            copy.text("libraryLoading", language),
                            style = BookclubThemeValues.type.bodyMedium,
                            color = BookclubThemeValues.colors.onSurfaceVariant,
                        )
                    } else {
                        BookclubNotice(copy.text("libraryLoadFailed", language), true)
                        BookclubButton(
                            copy.text("libraryRetry", language),
                            onClick = { actions.loadProduct(true) },
                            variant = BookclubButtonVariant.Tonal,
                            size = BookclubButtonSize.Medium,
                            enabled = !state.product.library.isLoading,
                        )
                    }
                } else if (needsLibraryHydration) {
                    // A confirmed Club reading already has a server-owned personal
                    // record. If the library refresh missed that row, never offer Add
                    // or a page action that could create a second unlinked record.
                    BookclubNotice(copy.text("libraryLoadFailed", language), true)
                    BookclubButton(
                        copy.text("libraryRetry", language),
                        onClick = { actions.loadProduct(true) },
                        variant = BookclubButtonVariant.Tonal,
                        size = BookclubButtonSize.Medium,
                        enabled = !state.product.library.isLoading,
                    )
                } else if (local == null) {
                    Text(
                        copy.text("clubVaultPersonalEditBody", language),
                        style = BookclubThemeValues.type.bodyMedium,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                    state.product.library.externalBookAddError?.let { BookclubNotice(it, true) }
                    BookclubButton(
                        copy.text(
                            if (isAddingToLibrary) "clubVaultAddingToLibrary" else "clubVaultAddToLibrary",
                            language,
                        ),
                        onClick = {
                            libraryAddKey?.let { externalId ->
                                actions.addClubBookToLibrary(book.book.source, externalId)
                            }
                        },
                        variant = if (needsSharedReadingSelection) {
                            BookclubButtonVariant.Tonal
                        } else {
                            BookclubButtonVariant.Solid
                        },
                        size = if (needsSharedReadingSelection) {
                            BookclubButtonSize.Medium
                        } else {
                            BookclubButtonSize.Large
                        },
                        isLoading = isAddingToLibrary,
                        enabled = !isAddingToLibrary && !libraryAddKey.isNullOrBlank(),
                    )
                }

                if (!needsSharedReadingSelection && !needsLibraryHydration) {
                    local?.let { entry ->
                        val isTerminal = entry.currentRecord?.readingStatus in setOf(
                            ReadingStatus.Completed,
                            ReadingStatus.Abandoned,
                        )
                        BookclubCard(
                            onClick = {
                                if (isTerminal) {
                                    actions.openDetail(AppRoute.PersonalBook(entry.id))
                                } else {
                                    actions.showSheet(ProductSheet.Page(entry.id))
                                }
                            },
                            containerColor = BookclubThemeValues.colors.tertiaryTint10,
                            contentPadding = BookclubSpace.cardPadding,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
                                BookclubProgressDial(
                                    entry.fraction,
                                    entry.currentRecord?.let { "${(entry.fraction * 100).roundToInt()}%" },
                                )
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.tightGap)) {
                                    Text(
                                        copy.text(if (entry.currentRecord == null) "bookStartPrompt" else "bookUpdatePrompt", language),
                                        style = BookclubThemeValues.type.headlineSmall,
                                    )
                                    if (entry.currentRecord != null) {
                                        Text(
                                            copy.text(
                                                "homePageOf",
                                                language,
                                                parameters = mapOf("page" to entry.currentPage.toString(), "total" to entry.pageCount.toString()),
                                            ),
                                            style = BookclubThemeValues.type.bodyMedium,
                                            color = BookclubThemeValues.colors.onSurfaceVariant,
                                        )
                                    }
                                }
                                Icon(
                                    Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                    contentDescription = null,
                                    modifier = Modifier.size(BookclubIconSize.small),
                                    tint = BookclubThemeValues.colors.tertiary,
                                )
                            }
                        }
                    }
                }

                // The page sheet opens from the progress card above, so its failure belongs
                // inside the same group instead of a page-section away from what failed.
                state.product.library.operationErrors[local?.id]?.let { BookclubNotice(it, true) }
            }

            if (viewerReading != null) {
                BookclubButton(
                    copy.text("clubRemoveReadingAction", language),
                    onClick = { actions.showSheet(ProductSheet.ClubReadingWithdrawal(clubId, viewerReading.id)) },
                    variant = BookclubButtonVariant.Ghost,
                    size = BookclubButtonSize.Medium,
                    enabled = !state.product.clubs.isMutating,
                )
            }

            local?.let { entry ->
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                    BookclubSectionTitle(copy.text("clubVaultPersonalRatingTitle", language))
                    BookclubRating(
                        value = entry.userBook.rating,
                        accessibilityValue = copy.text("clubVaultPersonalRatingTitle", language),
                        onChange = if (entry.id in state.product.library.mutatingIds) null else { rating ->
                            actions.setBookRating(entry.id, rating)
                        },
                    )
                }
            }

            if (shared != null || state.product.clubs.sharedErrors[key] == null) {
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                    BookclubSectionTitle(copy.text("clubVaultVerdictTitle", language))
                    val ratings = shared.orEmpty().mapNotNull(SharedClubBookEntry::rating) +
                        listOfNotNull(local?.userBook?.rating)
                    if (shared == null && state.product.clubs.sharedErrors[key] == null) {
                        ClubVaultVerdictLoading()
                    } else {
                        ClubVerdict(ratings, copy, language)
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                val hasOwnReview = local?.reviewAnnotation != null
                BookclubSectionTitle(
                    title = copy.text("bookNotesTitle", language),
                    leadingIcon = Icons.Outlined.FormatQuote,
                    leadingIconSize = BookclubIconSize.large,
                    leadingIconTint = BookclubThemeValues.grades.goldDeep,
                    actionLabel = local?.let {
                        copy.text(
                            when {
                                vaultTab == AnnotationKind.NOTE -> "clubVaultAddNote"
                                hasOwnReview -> "bookEditReviewShort"
                                else -> "clubVaultAddReview"
                            },
                            language,
                        )
                    },
                    onAction = local?.let { entry ->
                        {
                            requestedKind = vaultTab
                            noteEditorRequested = true
                            if (entry.userBook.annotations == null) {
                                actions.loadUserBookAnnotations(entry.id, entry.notesLoadFailed)
                            } else {
                                actions.loadAnnotationAudienceOptions(entry.id, false)
                            }
                        }
                    },
                )
                AnnotationKindTabs(
                    selected = vaultTab,
                    onSelect = { vaultTab = it },
                    noteLabel = copy.text("bookTabNotes", language),
                    reviewLabel = copy.text("bookTabReviews", language),
                    modifier = Modifier.testTag("club.annotations.tab"),
                )
                local?.let { entry ->
                    if (noteEditorRequested && entry.userBook.annotations == null) {
                        if (entry.notesLoadFailed) {
                            BookclubNotice(copy.text("bookLoadFailed", language), true)
                            BookclubButton(
                                copy.text("libraryRetry", language),
                                onClick = {
                                    noteEditorRequested = true
                                    actions.loadUserBookAnnotations(entry.id, true)
                                },
                                variant = BookclubButtonVariant.Text,
                                size = BookclubButtonSize.Medium,
                            )
                        } else {
                            Text(
                                copy.text("bookNotesLoading", language),
                                style = BookclubThemeValues.type.bodyMedium,
                                color = BookclubThemeValues.colors.onSurfaceVariant,
                            )
                        }
                    }
                }
                val sharedError = state.product.clubs.sharedErrors[key]
                when {
                    shared == null && sharedError == null ->
                        ClubVaultLoadingRows(copy.text("clubVaultLoading", language))
                    sharedError != null && shared == null -> BookclubNotice(sharedError, true)
                    else -> {
                        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
                            sharedError?.let { BookclubNotice(it, true) }
                            val inTab = shared.orEmpty().filter { entry ->
                                if (vaultTab == AnnotationKind.REVIEW) {
                                    entry.visibleAnnotations.any { it.isReview }
                                } else {
                                    true
                                }
                            }
                            if (inTab.isEmpty()) {
                                val reviews = vaultTab == AnnotationKind.REVIEW
                                BookclubEmptyState(
                                    copy.text(if (reviews) "clubVaultReviewsEmptyTitle" else "clubVaultEmptyTitle", language),
                                    copy.text(if (reviews) "clubVaultReviewsEmptyBody" else "clubVaultEmptyBody", language),
                                    if (reviews) Icons.Outlined.StarOutline else Icons.Outlined.FormatQuote,
                                    accent = if (reviews) BookclubThemeValues.accents.lagoon else BookclubThemeValues.accents.amber,
                                    action = local?.let {
                                        copy.text(
                                            when {
                                                !reviews -> "clubVaultAddNote"
                                                hasOwnReview -> "bookEditReviewShort"
                                                else -> "clubVaultAddReview"
                                            },
                                            language,
                                        )
                                    },
                                    onAction = local?.let { entry ->
                                        {
                                            requestedKind = vaultTab
                                            noteEditorRequested = true
                                            if (entry.userBook.annotations == null) {
                                                actions.loadUserBookAnnotations(entry.id, entry.notesLoadFailed)
                                            } else {
                                                actions.loadAnnotationAudienceOptions(entry.id, false)
                                            }
                                        }
                                    },
                                    actionVariant = BookclubButtonVariant.Ghost,
                                )
                            } else {
                                inTab.take(1).forEach {
                                    SharedVaultCard(
                                        entry = it,
                                        clubId = clubId,
                                        clubBookId = clubBookId,
                                        copy = copy,
                                        language = language,
                                        actions = actions,
                                        isViewer = it.membershipId == viewerMembershipId,
                                        viewerRating = local?.userBook?.rating,
                                        viewerTrackedPages = viewerTrackedPages,
                                        tab = vaultTab,
                                    )
                                }
                                if (inTab.size > 1) {
                                    BookclubButton(
                                        label = copy.text("bookViewMore", language),
                                        onClick = { allEntriesOpen = true },
                                        modifier = Modifier.testTag("club.annotations.view-more"),
                                        variant = BookclubButtonVariant.Tonal,
                                        size = BookclubButtonSize.Medium,
                                    )
                                }
                                if (allEntriesOpen) {
                                    ClubEntriesSheet(
                                        entries = inTab,
                                        clubId = clubId,
                                        clubBookId = clubBookId,
                                        copy = copy,
                                        language = language,
                                        actions = actions,
                                        viewerMembershipId = viewerMembershipId,
                                        viewerRating = local?.userBook?.rating,
                                        viewerTrackedPages = viewerTrackedPages,
                                        tab = vaultTab,
                                        onDismiss = { allEntriesOpen = false },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                BookclubSectionTitle(copy.text("reactionsTitle", language))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bookclubPress {
                            actions.openDetail(
                                AppRoute.Reactions(
                                    com.bookclub.app.core.product.ReactionsRoute(
                                        userBookId = local?.id,
                                        clubId = clubId,
                                        clubBookId = clubBookId,
                                        initialScope = com.bookclub.app.core.product.ReactionsScope.Club,
                                    ),
                                ),
                            )
                        }
                        .semantics {
                            this.role = Role.Button
                            contentDescription = copy.text("reactionsSeeAll", language)
                        },
                ) {
                    ClubReactionsCard(label = copy.text("reactionsSeeAll", language))
                }
            }
        }
    }
}

@Composable
internal fun ClubVaultLoadingState(label: String) {
    val type = BookclubThemeValues.type
    Column(
        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackLg),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd), verticalAlignment = Alignment.Top) {
            BookclubSkeletonCover(BookclubCoverMetric.heroWidth)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                BookclubSkeletonLine(type.headlineMedium)
                BookclubSkeletonLine(type.headlineMedium)
                BookclubSkeletonLine(type.bodyMedium, width = BookclubSpace.s6 * 2)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubSkeletonLine(type.headlineLarge, width = BookclubSpace.s6 * 3)
            ClubVaultVerdictLoading()
        }
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubSkeletonLine(type.headlineLarge, width = BookclubSpace.s6 * 4)
            ClubVaultLoadingRows(label)
        }
    }
}

@Composable
internal fun ClubVaultVerdictLoading() {
    val type = BookclubThemeValues.type
    BookclubCard(contentSpacing = BookclubSpace.stackMd) {
        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm), verticalAlignment = Alignment.Bottom) {
            BookclubSkeletonLine(type.displayLarge, width = BookclubSpace.s6)
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6)
                BookclubSkeletonLine(type.labelBold, width = BookclubSpace.s6 * 2)
            }
        }
        BookclubSkeletonLine(type.headlineSmall)
    }
}

@Composable
internal fun ClubVaultLoadingRows(label: String) {
    val type = BookclubThemeValues.type
    Column(
        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
    ) {
        repeat(2) {
            BookclubCard(contentPadding = BookclubSpace.cardPadding) {
                Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm), verticalAlignment = Alignment.CenterVertically) {
                    BookclubSkeletonCircle()
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                        BookclubSkeletonLine(type.bodyMedium)
                        BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6 * 2)
                    }
                    BookclubSkeletonLine(type.headlineSmall, width = BookclubSpace.stackMd)
                }
                Column(Modifier.padding(BookclubSpace.stackSm)) {
                    BookclubSkeletonLine(type.bodyLarge)
                    BookclubSkeletonLine(type.bodyLarge)
                }
            }
        }
    }
}

@Composable
internal fun ClubVerdict(ratings: List<Double>, copy: ProductCopy, language: ProductLanguage) {
    val average = if (ratings.isEmpty()) 0.0 else ratings.average()
    val spread = if (ratings.isEmpty()) 0.0 else ratings.max() - ratings.min()
    val variant = when {
        ratings.isEmpty() -> 1
        ratings.size == 1 -> 2
        spread == 0.0 -> 3
        spread >= 2.5 -> 4
        average >= 4.5 -> 5
        average >= 3.5 -> 6
        average >= 2.5 -> 7
        else -> 8
    }
    BookclubCard(
        contentPadding = BookclubSpace.cardPaddingLg,
        contentSpacing = BookclubSpace.stackMd,
    ) {
        if (ratings.isEmpty()) {
            Text(
                copy.text("clubVaultUnrated", language),
                style = BookclubThemeValues.type.headlineSmall,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        } else {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                Text(
                    formatClubRating(average),
                    style = BookclubThemeValues.type.displayLarge,
                    color = vaultGradeColor(average.roundToInt().coerceIn(1, 5)),
                )
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                    Text(copy.text("clubVaultOutOfFive", language), style = BookclubThemeValues.type.labelSmall)
                    Text(
                        copy.text(
                            "clubVaultVerdicts",
                            language,
                            variant = if (ratings.size == 1) 1 else 2,
                            parameters = mapOf("count" to ratings.size.toString()),
                        ),
                        style = BookclubThemeValues.type.labelBold,
                    )
                }
            }
        }
        Text(copy.text("clubVaultMood", language, variant = variant), style = BookclubThemeValues.type.headlineSmall)
        if (ratings.size >= 2) {
            val histogram = (1..5).map { rung -> ratings.count { it.roundToInt().coerceIn(1, 5) == rung } }
            val tallest = histogram.maxOrNull()?.coerceAtLeast(1) ?: 1
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1), verticalAlignment = Alignment.Bottom) {
                histogram.forEachIndexed { index, count ->
                    Column(
                        Modifier.weight(1f).clearAndSetSemantics {
                            contentDescription = copy.text(
                                "clubVaultStarCount",
                                language,
                                variant = if (count == 1) 1 else 2,
                                parameters = mapOf(
                                    "star" to (index + 1).toString(),
                                    "count" to count.toString(),
                                ),
                            )
                        },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier.height(BookclubSpace.minimumTouchTarget).fillMaxWidth(),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            Box(
                                Modifier.fillMaxWidth().height(
                                    if (count == 0) {
                                        BookclubSpace.tightGap
                                    } else {
                                        BookclubSpace.minimumTouchTarget * (count.toFloat() / tallest)
                                    },
                                )
                                    .background(
                                        if (count == 0) BookclubThemeValues.colors.surfaceContainerHigh
                                        else vaultGradeColor(index + 1),
                                        RoundedCornerShape(BookclubRadius.small),
                                    )
                            )
                        }
                        Text("${index + 1}", style = BookclubThemeValues.type.labelSmall)
                    }
                }
            }
        }
    }
}

internal const val CLUB_ENTRIES_PAGE_SIZE = 5

/** Every member's entry for the selected tab, five per page; the club page itself shows one. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClubEntriesSheet(
    entries: List<SharedClubBookEntry>,
    clubId: String,
    clubBookId: String,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    viewerMembershipId: String?,
    viewerRating: Double?,
    viewerTrackedPages: Int?,
    tab: String,
    onDismiss: () -> Unit,
) {
    var page by remember { mutableStateOf(1) }
    val pageCount = maxOf(1, (entries.size + CLUB_ENTRIES_PAGE_SIZE - 1) / CLUB_ENTRIES_PAGE_SIZE)
    val current = page.coerceIn(1, pageCount)
    val scroll = rememberScrollState()
    var opened by remember { mutableStateOf<Pair<SharedClubBookEntry, String>?>(null) }
    LaunchedEffect(current) { scroll.scrollTo(0) }
    opened?.let { (openedEntry, annotationId) ->
        ModalBottomSheet(
            onDismissRequest = { opened = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            modifier = Modifier.testTag("club.review.sheet"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = BookclubSpace.containerMargin)
                    .padding(bottom = BookclubSpace.containerMargin),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
            ) {
                Text(
                    copy.text("bookTabReviews", language),
                    modifier = Modifier.semantics { heading() },
                    style = BookclubThemeValues.type.headlineSmall,
                    color = BookclubThemeValues.colors.onSurface,
                )
                SharedVaultCard(
                    entry = openedEntry,
                    clubId = clubId,
                    clubBookId = clubBookId,
                    copy = copy,
                    language = language,
                    actions = actions,
                    isViewer = openedEntry.membershipId == viewerMembershipId,
                    viewerRating = viewerRating,
                    viewerTrackedPages = viewerTrackedPages,
                    tab = AnnotationKind.REVIEW,
                    fullReviewId = annotationId,
                )
            }
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = Modifier.testTag("club.entries.sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scroll)
                .padding(horizontal = BookclubSpace.containerMargin)
                .padding(bottom = BookclubSpace.containerMargin),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
        ) {
            Text(
                copy.text(if (tab == AnnotationKind.REVIEW) "bookTabReviews" else "bookTabNotes", language),
                modifier = Modifier.semantics { heading() },
                style = BookclubThemeValues.type.headlineSmall,
                color = BookclubThemeValues.colors.onSurface,
            )
            entries.drop((current - 1) * CLUB_ENTRIES_PAGE_SIZE).take(CLUB_ENTRIES_PAGE_SIZE).forEach {
                SharedVaultCard(
                    entry = it,
                    clubId = clubId,
                    clubBookId = clubBookId,
                    copy = copy,
                    language = language,
                    actions = actions,
                    isViewer = it.membershipId == viewerMembershipId,
                    viewerRating = viewerRating,
                    viewerTrackedPages = viewerTrackedPages,
                    tab = tab,
                    onOpenReview = { id -> opened = it to id },
                )
            }
            if (pageCount > 1) {
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                    Text(
                        copy.text(
                            "homePageOf",
                            language,
                            parameters = mapOf("page" to current.toString(), "total" to pageCount.toString()),
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("club.entries.page"),
                        style = BookclubThemeValues.type.labelBold,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                        BookclubButton(
                            label = copy.text("communityNotesPreviousPage", language),
                            onClick = { page = current - 1 },
                            modifier = Modifier.weight(1f).testTag("club.entries.previous"),
                            variant = BookclubButtonVariant.Tonal,
                            size = BookclubButtonSize.Medium,
                            enabled = current > 1,
                        )
                        BookclubButton(
                            label = copy.text("communityNotesNextPage", language),
                            onClick = { page = current + 1 },
                            modifier = Modifier.weight(1f).testTag("club.entries.next"),
                            variant = BookclubButtonVariant.Tonal,
                            size = BookclubButtonSize.Medium,
                            enabled = current < pageCount,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun SharedVaultCard(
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
                    RatingMark(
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
            if (!reviewsTab) entry.visibleNotes.forEach { VaultNote(it, accent.messageFill to accent.ink) }
        } else {
            entry.visibleAnnotations
                .filter { it.isReview == reviewsTab && (fullReviewId == null || it.annotationId == fullReviewId) }
                .forEach { annotation ->
                VaultNote(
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

@Composable
internal fun NotesOnlyMark(accessibilityLabel: String) {
    val tint = BookclubThemeValues.colors.onSurfaceVariant
    Box(
        modifier = Modifier
            .size(BookclubIconSize.medium)
            .clearAndSetSemantics { contentDescription = accessibilityLabel }
            .drawWithContent {
                drawContent()
                drawLine(
                    color = tint,
                    start = Offset(size.width * 0.15f, size.height * 0.85f),
                    end = Offset(size.width * 0.85f, size.height * 0.15f),
                    strokeWidth = BookclubRadius.ghostBorder.toPx(),
                    cap = StrokeCap.Round,
                )
            },
    ) {
        Icon(
            imageVector = Icons.Outlined.StarOutline,
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
            tint = tint,
        )
    }
}

@Composable
internal fun VaultNote(
    text: String,
    colors: Pair<Color, Color>?,
    label: String? = null,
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
            RoundedCornerShape(BookclubRadius.small),
        ).padding(BookclubSpace.stackSm),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
        ) {
            label?.let {
                Text(
                    it,
                    style = BookclubThemeValues.type.labelSmall,
                    color = colors?.second ?: BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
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

@Composable
internal fun RatingMark(rating: Double, accessibilityLabel: String) {
    Row(
        modifier = Modifier.clearAndSetSemantics { contentDescription = accessibilityLabel },
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.tightGap),
    ) {
        (1..5).forEach { star ->
            val fill = (rating - (star - 1)).coerceIn(0.0, 1.0)
            Icon(
                when {
                    fill >= 1.0 -> Icons.Filled.Star
                    fill >= 0.5 -> Icons.AutoMirrored.Filled.StarHalf
                    else -> Icons.Outlined.StarOutline
                },
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.small),
                tint = if (fill > 0.0) vaultGradeColor(star) else BookclubThemeValues.colors.outlineVariant,
            )
        }
    }
}

@Composable
internal fun vaultGradeColor(star: Int): Color = when (star) {
    1 -> BookclubThemeValues.grades.one
    2 -> BookclubThemeValues.grades.two
    3 -> BookclubThemeValues.grades.three
    4 -> BookclubThemeValues.grades.four
    else -> BookclubThemeValues.grades.goldDeep
}
