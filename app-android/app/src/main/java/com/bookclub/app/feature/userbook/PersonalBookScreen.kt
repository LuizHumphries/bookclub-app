package com.bookclub.app.feature.userbook

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.product.userbook.AnnotationKind
import com.bookclub.app.core.product.userbook.BookNoteDeletion
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.core.product.reactions.ReactionsRoute
import com.bookclub.app.core.product.reactions.ReactionsScope
import com.bookclub.app.core.product.userbook.ReadingStatus
import com.bookclub.app.core.product.userbook.UserBookAnnotation
import com.bookclub.app.core.product.userbook.UserBookAnnotationAudience
import com.bookclub.app.core.product.userbook.UserBookAnnotationVisibility
import com.bookclub.app.core.product.reactions.takeCodePoints
import com.bookclub.app.feature.clubs.displayName
import com.bookclub.app.feature.communitynotes.ShareWithCommunityToggle
import com.bookclub.app.feature.reactions.ClubReactionsCard
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.ProgressHistorySection
import com.bookclub.app.ui.components.BookclubBackHeader
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubClubTape
import com.bookclub.app.ui.components.BookclubCommunityRating
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubDropdownMenuItem
import com.bookclub.app.ui.components.BookclubField
import com.bookclub.app.ui.components.BookclubIconButton
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.components.BookclubProgressDial
import com.bookclub.app.ui.components.BookclubRating
import com.bookclub.app.ui.components.BookclubSectionTitle
import com.bookclub.app.ui.components.BookclubStatusBadge
import com.bookclub.app.ui.components.BookclubStatusBadgeTone
import com.bookclub.app.ui.components.BookclubTextButton
import com.bookclub.app.ui.theme.BookclubAccent
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubNookArtMetric
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubReviewMetric
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.PageBackdrop
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonalBookScreen(
    userBookId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val entry = state.product.library.entries.firstOrNull { it.id == userBookId }
    if (entry == null) {
        BookclubPage(flow = BookclubPageFlow.Page, backdrop = PageBackdrop.None) {
            BookclubBackHeader(copy.text("backAction", language), actions.closeDetail)
            if (state.product.library.isInitialLoad) {
                PersonalBookLoadingState(copy.text("libraryLoading", language))
            } else {
                BookclubNotice(copy.text("bookLoadFailed", language), true)
            }
        }
        return
    }
    val isWorking = userBookId in state.product.library.mutatingIds
    val hasPendingCompletionCorrection = userBookId in state.product.library.pendingCompletionCorrectionIds
    val menuActions = bookMenuActions(entry, hasPendingCompletionCorrection)
    var menuOpen by remember(userBookId) { mutableStateOf(false) }
    var isComposingNote by remember(userBookId) { mutableStateOf(false) }
    var correctConfirmation by remember(userBookId) { mutableStateOf(false) }
    var draftNote by remember(userBookId) { mutableStateOf("") }
    var draftKind by remember(userBookId) { mutableStateOf(AnnotationKind.NOTE) }
    var annotationTab by remember(userBookId) { mutableStateOf(AnnotationKind.NOTE) }
    var noteToDelete by remember(userBookId) { mutableStateOf<BookNoteDeletion?>(null) }
    var notesAfterAdding by remember(userBookId) { mutableStateOf<List<String>?>(null) }
    var audienceDialogOpen by remember(userBookId) { mutableStateOf(false) }
    var audienceDialogApplying by remember(userBookId) { mutableStateOf(false) }
    var audienceDialogObservedWorking by remember(userBookId) { mutableStateOf(false) }
    var draftSharesWithCommunity by remember(userBookId) { mutableStateOf(false) }
    var audienceDialogInitialAudience by remember(userBookId) {
        mutableStateOf<UserBookAnnotationAudience>(UserBookAnnotationAudience.AllClubs)
    }
    var audienceDialogInitialShared by remember(userBookId) { mutableStateOf(false) }
    var allNotesOpen by remember(userBookId) { mutableStateOf(false) }
    var reviewOpen by remember(userBookId) { mutableStateOf(false) }
    var audienceDialogAnnotationId by remember(userBookId) { mutableStateOf<String?>(null) }
    val connectedClub = connectedClub(entry, state)
    val audienceOptions = state.product.library.annotationAudienceOptions[userBookId].orEmpty()
    val audienceLoading = userBookId in state.product.library.annotationAudienceLoadingIds
    val audienceDialogError = state.product.library.operationErrors[entry.id]

    LaunchedEffect(audienceDialogApplying, isWorking, audienceDialogError) {
        if (!audienceDialogApplying) return@LaunchedEffect
        if (isWorking) {
            audienceDialogObservedWorking = true
        } else if (audienceDialogObservedWorking) {
            audienceDialogApplying = false
            audienceDialogObservedWorking = false
            if (audienceDialogError == null) {
                audienceDialogOpen = false
            }
        }
    }

    LaunchedEffect(entry.notes) {
        val expected = notesAfterAdding
        if (expected != null && entry.notes.size == expected.size &&
            entry.notes.groupingBy { it }.eachCount() == expected.groupingBy { it }.eachCount()
        ) {
            draftNote = ""
            draftSharesWithCommunity = false
            isComposingNote = false
            notesAfterAdding = null
        }
    }

    LaunchedEffect(entry.reviewAnnotation?.annotationId) {
        if (entry.reviewAnnotation != null && isComposingNote && draftKind == AnnotationKind.REVIEW) {
            draftNote = ""
            draftKind = AnnotationKind.NOTE
            draftSharesWithCommunity = false
            isComposingNote = false
        }
    }

    fun openAudienceDialog(
        annotationId: String?,
        initialAudience: UserBookAnnotationAudience,
        initialShared: Boolean,
    ) {
        audienceDialogApplying = false
        audienceDialogObservedWorking = false
        audienceDialogAnnotationId = annotationId
        audienceDialogInitialAudience = initialAudience
        audienceDialogInitialShared = initialShared
        actions.loadAnnotationAudienceOptions(entry.id, false)
        audienceDialogOpen = true
    }

    @Composable
    fun NoteCard(text: String, annotation: UserBookAnnotation?, index: Int, accentOverride: BookclubAccent? = null, onClick: (() -> Unit)? = null) {
        // Legacy notes (no annotation) keep the historical All clubs default; a saved note whose
        // audience is unknown or malformed fails closed to Only me, like iOS.
        val audience = when {
            annotation == null -> UserBookAnnotationAudience.AllClubs
            else -> annotation.audience ?: UserBookAnnotationAudience.Private
        }
        val accent = accentOverride ?: noteAccent(audience)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = BookclubSpace.micro)
                .clip(RoundedCornerShape(BookclubRadius.card))
                .then(if (onClick != null && !isWorking) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
                .background(accent.fill)
                .padding(BookclubSpace.stackSm),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
            ) {
                Text(
                    text,
                    style = BookclubThemeValues.type.bodyMediumStrong,
                    color = accent.ink,
                )
                val shared = annotation?.sharedWithCommunity ?: false
                val label = noteAudienceChipLabel(audience, shared, copy, language)
                NoteAudienceChip(
                    icon = notePrivacyIcon(audience.visibility),
                    label = label,
                    tint = accent.ink,
                    contentDescription = copy.text(
                        "bookNoteAudienceAccessibility",
                        language,
                        parameters = mapOf("audience" to label),
                    ),
                    // Legacy notes may have text without the stable annotation
                    // ID required by the audience PATCH endpoint.
                    enabled = !isWorking && annotation != null,
                    modifier = Modifier.testTag("note.audience.${annotation?.annotationId ?: "legacy"}"),
                    onClick = {
                        openAudienceDialog(
                            annotationId = annotation?.annotationId,
                            initialAudience = audience,
                            initialShared = shared,
                        )
                    },
                )
            }
            // Quiet by default: a destructive action should not out-shout the note it
            // belongs to. The confirmation dialog carries the weight.
            BookclubIconButton(
                icon = Icons.Outlined.Delete,
                contentDescription = copy.text("bookDeleteNote", language),
                onClick = {
                    noteToDelete = BookNoteDeletion(
                        index = index,
                        notes = entry.notes,
                        annotationId = annotation?.annotationId,
                    )
                },
                enabled = !isWorking,
                tint = accent.ink,
            )
        }
    }

    @Composable
    fun NoteRows(entry: LibraryEntry, limit: Int?) {
        // Reviews are presented in their own section and are not part of `entry.notes`.
        val textAnnotations = entry.noteAnnotations.filter { it.text != null && !it.isReview }
        entry.notes.forEachIndexed { index, note ->
            if (limit != null && index >= limit) return@forEachIndexed
            NoteCard(note, textAnnotations.getOrNull(index), index)
        }
    }

    BookclubPage(
        flow = BookclubPageFlow.Page,
        backdrop = PageBackdrop.None,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            connectedClub?.let { club ->
                val displayName = club.displayName(copy, language)
                BookclubClubTape(
                    clubName = displayName,
                    active = entry.status == ReadingStatus.Reading,
                    accessibilityLabel = copy.text(
                        "bookReadingWithClubAccessibility",
                        language,
                        parameters = mapOf("clubName" to displayName),
                    ),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                BookclubBackHeader(
                    label = copy.text("backAction", language),
                    onBack = actions.closeDetail,
                    trailing = {
                        Box {
                            if (isWorking) {
                                CircularProgressIndicator(
                                    Modifier.size(BookclubIconSize.extraLarge),
                                    color = BookclubThemeValues.colors.primary,
                                )
                            } else {
                                BookclubIconButton(
                                    icon = Icons.Outlined.MoreHoriz,
                                    contentDescription = copy.text("bookMoreActions", language),
                                    onClick = { menuOpen = true },
                                )
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                menuActions.forEach { action ->
                                    BookclubDropdownMenuItem(
                                        label = bookMenuLabel(action, copy, language),
                                        icon = bookMenuIcon(action),
                                        onClick = {
                                            menuOpen = false
                                            when (action) {
                                                BookMenuAction.ReadAgain,
                                                BookMenuAction.StartAgain -> actions.startOrResumeReading(entry.id)
                                                BookMenuAction.DidNotFinish -> correctConfirmation = true
                                                is BookMenuAction.Move -> actions.transitionReading(entry.id, action.transition)
                                            }
                                        },
                                    )
                                }
                                if (bookMenuShowsRemoveSeparator(menuActions)) {
                                    HorizontalDivider()
                                }
                                BookclubDropdownMenuItem(
                                    label = copy.text("bookRemove", language),
                                    icon = Icons.Outlined.Delete,
                                    destructive = true,
                                    onClick = {
                                        menuOpen = false
                                        actions.showSheet(ProductSheet.RemoveBook(entry.id))
                                    },
                                )
                            }
                        }
                    },
                )

                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
                    verticalAlignment = Alignment.Top,
                ) {
                    BookclubCover(
                        entry.book.title,
                        entry.book.normalizedCoverUrl,
                        width = BookclubCoverMetric.largeWidth,
                    )
                    Column(
                        Modifier.weight(1f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(BookclubSpace.detailMetadataGap),
                    ) {
                        Text(entry.book.title, style = BookclubThemeValues.type.headlineMedium)
                        Text(
                            entry.book.authorLine,
                            style = BookclubThemeValues.type.bodyMedium,
                            color = BookclubThemeValues.colors.onSurfaceVariant,
                        )
                        entry.book.publisher.takeIf(String::isNotBlank)?.let {
                            Text(it, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BookclubStatusBadge(
                                statusLabel(entry, copy, language),
                                tone = if (entry.status == ReadingStatus.Reading || entry.status == ReadingStatus.Completed) {
                                    BookclubStatusBadgeTone.Progress
                                } else {
                                    BookclubStatusBadgeTone.Neutral
                                },
                            )
                            bookCategory(entry, copy, language)?.let { BookclubStatusBadge(it) }
                        }
                        Spacer(Modifier.weight(1f))
                        BookclubButton(
                            label = copy.text("bookViewMoreDetails", language),
                            onClick = { actions.openDetail(AppRoute.BookDetails(entry.id)) },
                            modifier = Modifier.offset(y = BookclubSpace.stackSm).testTag("book.details.open"),
                            variant = BookclubButtonVariant.Text,
                            size = BookclubButtonSize.Medium,
                            fullWidth = false,
                            trailingIcon = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        )
                    }
                }
            }
        }

        if (entry.isFinished) {
            FinishedPanel(
                entry = entry,
                copy = copy,
                language = language,
                isWorking = isWorking,
                actions = actions,
                onCorrect = { correctConfirmation = true },
                onDeletePending = {
                    entry.currentRecord?.let { record ->
                        actions.showSheet(ProductSheet.DeleteReading(entry.id, record.id))
                    }
                },
            )
        } else {
            BookclubCard(
                enabled = !isWorking,
                onClick = { actions.showSheet(ProductSheet.Page(entry.id)) },
                modifier = Modifier.testTag("reading.progress.open"),
                containerColor = BookclubThemeValues.colors.tertiaryTint10,
                contentPadding = BookclubSpace.cardPadding,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
                    BookclubProgressDial(
                        fraction = entry.fraction,
                        text = entry.currentRecord?.let { "${(entry.fraction * 100).roundToInt()}%" },
                    )
                    Column(
                        Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(BookclubSpace.tightGap),
                    ) {
                        Text(
                            copy.text(if (entry.currentRecord == null) "bookStartPrompt" else "bookUpdatePrompt", language),
                            style = BookclubThemeValues.type.headlineSmall,
                        )
                        if (entry.currentRecord != null) {
                            Text(
                                pageLineForBook(copy, language, entry.currentPage, entry.pageCount),
                                style = BookclubThemeValues.type.bodyMedium,
                                color = BookclubThemeValues.colors.onSurfaceVariant,
                            )
                        }
                    }
                    Icon(
                        Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = BookclubThemeValues.colors.tertiary,
                        modifier = Modifier.size(BookclubIconSize.small),
                    )
                }
            }
        }

        if (entry.previousReadings.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                BookclubSectionTitle(copy.text("bookReadingHistoryTitle", language))
                BookclubCard(contentPadding = BookclubSpace.zero, contentSpacing = BookclubSpace.zero) {
                    entry.previousReadings.forEachIndexed { index, record ->
                        ReadingHistoryRow(
                            entry,
                            record,
                            index,
                            copy,
                            language,
                            onDelete = { actions.showSheet(ProductSheet.DeleteReading(entry.id, record.id)) },
                            onConfirm = if (record.confirmationPending) {
                                { actions.confirmImportedReadingRecord(record.id) }
                            } else null,
                        )
                        if (index != entry.previousReadings.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = BookclubSpace.cardPadding),
                                color = BookclubThemeValues.colors.outlineVariant,
                            )
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubSectionTitle(copy.text("bookRatingTitle", language))
            BookclubRating(
                value = entry.userBook.rating,
                accessibilityValue = copy.text("bookRatingTitle", language),
                onChange = if (isWorking) null else { rating -> actions.setBookRating(entry.id, rating) },
            )
        }

        entry.book.communityRating?.let { BookclubCommunityRating(it, copy, language) }

        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    copy.text("bookNotesTitle", language),
                    modifier = Modifier.weight(1f).semantics { heading() },
                    style = BookclubThemeValues.type.headlineLarge,
                    color = BookclubThemeValues.colors.onSurface,
                )
            }
            AnnotationKindTabs(
                selected = annotationTab,
                onSelect = { annotationTab = it },
                noteLabel = copy.text("bookTabNotes", language),
                reviewLabel = copy.text("bookTabReviews", language),
                modifier = Modifier.testTag("annotations.tab"),
            )
            val canWrite = entry.notesLoaded && !isWorking
            if (annotationTab == AnnotationKind.REVIEW) {
                val review = entry.reviewAnnotation
                if (review != null) {
                    var fullHeightPx by remember(review.annotationId, review.text) { mutableIntStateOf(0) }
                    val maxHeightPx = with(LocalDensity.current) { BookclubReviewMetric.previewMaxHeight.roundToPx() }
                    val isTruncated = fullHeightPx > maxHeightPx
                    val reviewFill = BookclubThemeValues.accents.lagoon.fill
                    Column(
                        modifier = Modifier.testTag("review.section"),
                        verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = BookclubReviewMetric.previewMaxHeight)
                                .clip(RoundedCornerShape(BookclubRadius.card)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .wrapContentHeight(align = Alignment.Top, unbounded = true)
                                    .onSizeChanged { fullHeightPx = it.height },
                            ) {
                                NoteCard(
                                    text = review.text.orEmpty(),
                                    annotation = review,
                                    index = -1,
                                    accentOverride = BookclubThemeValues.accents.lagoon,
                                    onClick = {
                                        openAudienceDialog(
                                            annotationId = review.annotationId,
                                            initialAudience = review.audience ?: UserBookAnnotationAudience.Private,
                                            initialShared = review.sharedWithCommunity,
                                        )
                                    },
                                )
                            }
                            if (isTruncated) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .height(BookclubReviewMetric.previewFadeHeight)
                                        .background(
                                            Brush.verticalGradient(listOf(reviewFill.copy(alpha = 0f), reviewFill)),
                                        ),
                                )
                            }
                        }
                        AnnotationFooter(
                            viewMoreLabel = if (isTruncated) copy.text("bookViewMore", language) else null,
                            viewMoreTag = "review.see-all",
                            onViewMore = { reviewOpen = true },
                            writeLabel = copy.text("bookEditReviewShort", language),
                            writeTag = "review.write",
                            enabled = !isWorking,
                            onWrite = {
                                openAudienceDialog(
                                    annotationId = review.annotationId,
                                    initialAudience = review.audience ?: UserBookAnnotationAudience.Private,
                                    initialShared = review.sharedWithCommunity,
                                )
                            },
                        )
                    }
                } else {
                    BookclubCard(contentPadding = BookclubSpace.cardPadding) {
                        Text(
                            copy.text("bookReviewsEmpty", language),
                            style = BookclubThemeValues.type.bodyMedium,
                            color = BookclubThemeValues.colors.onSurfaceVariant,
                        )
                        BookclubButton(
                            label = copy.text("bookCreateReview", language),
                            onClick = {
                                draftKind = AnnotationKind.REVIEW
                                isComposingNote = true
                            },
                            modifier = Modifier.testTag("review.create"),
                            variant = BookclubButtonVariant.Ghost,
                            size = BookclubButtonSize.Medium,
                            enabled = canWrite,
                        )
                    }
                }
            } else {
                BookclubCard(contentPadding = BookclubSpace.cardPadding) {
                    if (!entry.notesLoaded && !entry.notesLoadFailed) {
                        Text(
                            copy.text("bookNotesLoading", language),
                            style = BookclubThemeValues.type.bodyMedium,
                            color = BookclubThemeValues.colors.onSurfaceVariant,
                        )
                    } else if (entry.notesLoadFailed) {
                        BookclubNotice(copy.text("bookLoadFailed", language), true)
                        BookclubButton(
                            label = copy.text("libraryRetry", language),
                            onClick = { actions.openDetail(com.bookclub.app.app.AppRoute.PersonalBook(userBookId)) },
                            variant = BookclubButtonVariant.Text,
                        )
                    } else if (entry.notes.isEmpty()) {
                        Text(
                            copy.text("bookNotesEmpty", language),
                            style = BookclubThemeValues.type.bodyMedium,
                            color = BookclubThemeValues.colors.onSurfaceVariant,
                        )
                        BookclubButton(
                            label = copy.text("bookCreateNote", language),
                            onClick = {
                                draftKind = AnnotationKind.NOTE
                                isComposingNote = true
                            },
                            modifier = Modifier.testTag("note.create"),
                            variant = BookclubButtonVariant.Ghost,
                            size = BookclubButtonSize.Medium,
                            enabled = canWrite,
                        )
                    } else {
                        NoteRows(entry, limit = NOTE_PREVIEW_LIMIT)
                        AnnotationFooter(
                            viewMoreLabel = if (entry.notes.size > NOTE_PREVIEW_LIMIT) {
                                copy.text("bookViewMore", language)
                            } else null,
                            viewMoreTag = "notes.see-all",
                            onViewMore = { allNotesOpen = true },
                            writeLabel = copy.text("bookWriteNote", language),
                            writeTag = "note.create",
                            enabled = canWrite,
                            onWrite = {
                                draftKind = AnnotationKind.NOTE
                                isComposingNote = true
                            },
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubSectionTitle(title = copy.text("reactionsTitle", language))
            BookclubCard(
                onClick = {
                    actions.openDetail(
                        AppRoute.Reactions(
                            com.bookclub.app.core.product.reactions.ReactionsRoute(
                                userBookId = entry.id,
                                initialScope = com.bookclub.app.core.product.reactions.ReactionsScope.Yours,
                            ),
                        ),
                    )
                },
                onClickLabel = copy.text("reactionsSeeAll", language),
                modifier = Modifier.testTag("reactions.open"),
                contentPadding = BookclubSpace.zero,
            ) {
                ClubReactionsCard(
                    label = copy.text("reactionsSeeAll", language),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        entry.currentRecord?.let { record ->
            ProgressHistorySection(
                recordId = record.id,
                refreshToken = record.updatedAt,
                copy = copy,
                language = language,
                actions = actions,
            )
        }


        state.product.library.operationErrors[entry.id]?.let { BookclubNotice(it, true) }
        entry.reviewAnnotation?.takeIf { userBookId in state.product.library.reviewConflictIds }?.let { review ->
            BookclubButton(
                label = copy.text("bookReviewEdit", language),
                onClick = {
                    openAudienceDialog(
                        annotationId = review.annotationId,
                        initialAudience = review.audience ?: UserBookAnnotationAudience.Private,
                        initialShared = review.sharedWithCommunity,
                    )
                },
                modifier = Modifier.testTag("review.edit"),
                variant = BookclubButtonVariant.Ghost,
                size = BookclubButtonSize.Medium,
            )
        }
    }

    if (isComposingNote) {
        ModalBottomSheet(
            onDismissRequest = { if (!isWorking) isComposingNote = false },
            sheetState = rememberModalBottomSheetState(
                skipPartiallyExpanded = true,
                confirmValueChange = { !isWorking },
            ),
            modifier = Modifier.testTag("note.composer.sheet"),
            dragHandle = null,
        ) {
          Box(modifier = Modifier.fillMaxSize()) {
            NookArtBackdrop(Modifier.align(Alignment.TopCenter))
            NookSheetHandle(Modifier.align(Alignment.TopCenter))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(top = BookclubNookArtMetric.contentTopInset)
                    .padding(horizontal = BookclubSpace.containerMargin)
                    .padding(bottom = BookclubSpace.containerMargin),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                    Text(
                        copy.text(
                            if (draftKind == AnnotationKind.REVIEW) "bookNewReviewTitle" else "bookNewNoteTitle",
                            language,
                        ),
                        modifier = Modifier.semantics { heading() },
                        style = BookclubThemeValues.type.headlineSmall,
                        color = BookclubThemeValues.colors.onSurface,
                    )
                    Text(
                        entry.book.title,
                        style = BookclubThemeValues.type.labelSmall,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                val note = draftNote.trim()
                val isReviewDraft = draftKind == AnnotationKind.REVIEW
                val maxCodePoints = if (isReviewDraft) {
                    AnnotationKind.REVIEW_MAX_CODE_POINTS
                } else {
                    AnnotationKind.NOTE_MAX_CODE_POINTS
                }
                // One review per book: once it exists it is edited, not composed again.
                if (entry.reviewAnnotation == null) {
                    AnnotationKindTabs(
                        selected = draftKind,
                        onSelect = { kind ->
                            draftKind = kind
                            if (kind == AnnotationKind.NOTE) {
                                draftNote = draftNote.takeCodePoints(AnnotationKind.NOTE_MAX_CODE_POINTS)
                            }
                        },
                        noteLabel = copy.text("bookKindNote", language),
                        reviewLabel = copy.text("bookKindReview", language),
                        modifier = Modifier.testTag("note.composer.kind"),
                    )
                }
                BookclubField(
                    label = copy.text(if (isReviewDraft) "bookReviewLabel" else "bookKindNote", language),
                    placeholder = copy.text(if (isReviewDraft) "bookReviewPlaceholder" else "bookNotePlaceholder", language),
                    value = draftNote,
                    onValueChange = { draftNote = it.takeCodePoints(maxCodePoints) },
                    enabled = !isWorking,
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.testTag("note.composer.text"),
                )
                Text(
                    "${draftNote.codePointCount(0, draftNote.length)} / $maxCodePoints",
                    modifier = Modifier.fillMaxWidth().testTag("note.composer.counter"),
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                    textAlign = TextAlign.End,
                )
                ShareWithCommunityToggle(
                    checked = draftSharesWithCommunity,
                    onCheckedChange = { draftSharesWithCommunity = it },
                    identifier = "note.share-community.draft",
                    copy = copy,
                    language = language,
                    enabled = !isWorking,
                )
                BookclubButton(
                    label = copy.text("bookNoteSave", language),
                    onClick = {
                        // New notes start visible to all the reader's clubs; the switch only
                        // decides whether the same note is also shown, anonymously, on the book page.
                        if (isReviewDraft) {
                            actions.addBookReview(
                                entry.id,
                                note,
                                UserBookAnnotationAudience.AllClubs,
                                draftSharesWithCommunity,
                            )
                        } else {
                            val updatedNotes = entry.notes + note
                            notesAfterAdding = updatedNotes
                            actions.setBookNotesAudience(
                                entry.id,
                                updatedNotes,
                                UserBookAnnotationAudience.AllClubs,
                                draftSharesWithCommunity,
                            )
                        }
                    },
                    modifier = Modifier.testTag("note.composer.save"),
                    enabled = note.isNotEmpty() && !isWorking,
                    isLoading = isWorking,
                )
            }
          }
        }
    }

    if (allNotesOpen) {
        ModalBottomSheet(
            onDismissRequest = { allNotesOpen = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            modifier = Modifier.testTag("notes.all.sheet"),
            dragHandle = null,
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                NookArtBackdrop(Modifier.align(Alignment.TopCenter))
            NookSheetHandle(Modifier.align(Alignment.TopCenter))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(top = BookclubNookArtMetric.contentTopInset)
                        .padding(horizontal = BookclubSpace.containerMargin)
                        .padding(bottom = BookclubSpace.containerMargin),
                    verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                ) {
                    Text(
                        copy.text("bookNotesAllTitle", language),
                        modifier = Modifier.semantics { heading() },
                        style = BookclubThemeValues.type.headlineSmall,
                        color = BookclubThemeValues.colors.onSurface,
                    )
                    BookclubButton(
                        label = copy.text("bookWriteNote", language),
                        onClick = {
                            allNotesOpen = false
                            draftKind = AnnotationKind.NOTE
                            isComposingNote = true
                        },
                        modifier = Modifier.testTag("notes.write"),
                        variant = BookclubButtonVariant.Ghost,
                        size = BookclubButtonSize.Medium,
                        enabled = entry.notesLoaded && !isWorking,
                    )
                    NoteRows(entry, limit = null)
                }
            }
        }
    }

    if (reviewOpen) {
        ModalBottomSheet(
            onDismissRequest = { reviewOpen = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            modifier = Modifier.testTag("review.sheet"),
            dragHandle = null,
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                NookArtBackdrop(Modifier.align(Alignment.TopCenter))
            NookSheetHandle(Modifier.align(Alignment.TopCenter))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(top = BookclubNookArtMetric.contentTopInset)
                        .padding(horizontal = BookclubSpace.containerMargin)
                        .padding(bottom = BookclubSpace.containerMargin),
                    verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                ) {
                    Text(
                        copy.text("bookReviewTitle", language),
                        modifier = Modifier.semantics { heading() },
                        style = BookclubThemeValues.type.headlineSmall,
                        color = BookclubThemeValues.colors.onSurface,
                    )
                    entry.reviewAnnotation?.let { review ->
                        val audience = review.audience ?: UserBookAnnotationAudience.Private
                        NoteCard(
                            text = review.text.orEmpty(),
                            annotation = review,
                            index = -1,
                            accentOverride = BookclubThemeValues.accents.lagoon,
                            onClick = {
                                reviewOpen = false
                                openAudienceDialog(review.annotationId, audience, review.sharedWithCommunity)
                            },
                        )
                        BookclubButton(
                            label = copy.text("bookEditReviewShort", language),
                            onClick = {
                                reviewOpen = false
                                openAudienceDialog(review.annotationId, audience, review.sharedWithCommunity)
                            },
                            modifier = Modifier.testTag("review.sheet.edit"),
                            variant = BookclubButtonVariant.Ghost,
                            size = BookclubButtonSize.Medium,
                        enabled = !isWorking,
                        )
                    }
                }
            }
        }
    }

    if (audienceDialogOpen) {
        NoteAudienceEditorDialog(
            copy = copy,
            language = language,
            options = audienceOptions,
            isLoading = audienceLoading,
            initialAudience = audienceDialogInitialAudience,
            initialShared = audienceDialogInitialShared,
            isApplying = audienceDialogApplying || isWorking,
            onApply = { audience, shared ->
                val annotationId = audienceDialogAnnotationId
                val audienceChanged = audience != audienceDialogInitialAudience
                val sharedChanged = shared != audienceDialogInitialShared
                val effectiveAudience = if (audienceChanged) audience else null
                // A private note can never be shared; the server already cleared the flag.
                val effectiveShared = if (
                    audience.visibility != UserBookAnnotationVisibility.Private &&
                    (sharedChanged || audienceChanged && shared)
                ) shared else null
                if (annotationId == null) return@NoteAudienceEditorDialog
                if (effectiveAudience == null && effectiveShared == null) {
                    audienceDialogOpen = false
                } else {
                    audienceDialogObservedWorking = false
                    audienceDialogApplying = true
                    actions.updateBookNoteAudienceAndSharing(entry.id, annotationId, effectiveAudience, effectiveShared)
                }
            },
            onDismiss = {
                if (!audienceDialogApplying && !isWorking) {
                    audienceDialogObservedWorking = false
                    audienceDialogOpen = false
                }
            },
        )
    }

    noteToDelete?.let { deletion ->
        AlertDialog(
            onDismissRequest = { noteToDelete = null },
            title = { Text(copy.text("bookDeleteNoteTitle", language)) },
            text = { Text(copy.text("bookDeleteNoteBody", language)) },
            confirmButton = {
                BookclubTextButton(
                    label = copy.text("bookDeleteNote", language),
                    onClick = {
                        noteToDelete = null
                        actions.deleteBookNote(entry.id, deletion)
                    },
                    enabled = !isWorking,
                    color = BookclubThemeValues.colors.error,
                )
            },
            dismissButton = {
                BookclubTextButton(
                    label = copy.text("bookCancel", language),
                    onClick = { noteToDelete = null },
                )
            },
        )
    }

    if (correctConfirmation) {
        AlertDialog(
            onDismissRequest = { correctConfirmation = false },
            title = { Text(copy.text("bookDidNotFinish", language)) },
            text = { Text(copy.text("bookDidNotFinishBody", language)) },
            confirmButton = {
                BookclubTextButton(
                    label = copy.text("bookDidNotFinishConfirm", language),
                    onClick = {
                        correctConfirmation = false
                        actions.correctCompletion(entry.id)
                    },
                    color = BookclubThemeValues.colors.error,
                )
            },
            dismissButton = {
                BookclubTextButton(
                    label = copy.text("bookCancel", language),
                    onClick = { correctConfirmation = false },
                )
            },
        )
    }

}
