package com.bookclub.app.ui

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import com.bookclub.app.ui.components.BookclubSkeletonCircle
import com.bookclub.app.ui.components.BookclubSkeletonCover
import com.bookclub.app.ui.components.BookclubSkeletonLine
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.draw.clip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.Club
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.ui.components.BookclubPartialDatePicker
import com.bookclub.app.core.product.ClubBookAudienceOption
import com.bookclub.app.core.product.AnnotationKind
import com.bookclub.app.core.product.BookNoteDeletion
import com.bookclub.app.core.product.UserBookAnnotation
import com.bookclub.app.core.product.takeCodePoints
import com.bookclub.app.core.product.UserBookAnnotationAudience
import com.bookclub.app.core.product.UserBookAnnotationVisibility
import com.bookclub.app.core.product.LibraryEntry
import com.bookclub.app.core.product.ReadingRecord
import com.bookclub.app.core.product.ReadingStatus
import com.bookclub.app.core.product.ReadingTransition
import com.bookclub.app.ui.components.BookclubBackHeader
import com.bookclub.app.ui.components.BookclubStatusBadge
import com.bookclub.app.ui.components.BookclubStatusBadgeTone
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubCommunityRating
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubChip
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubClubTape
import com.bookclub.app.ui.components.BookclubCompletionStats
import com.bookclub.app.ui.components.BookclubDropdownMenuItem
import com.bookclub.app.ui.components.BookclubField
import com.bookclub.app.ui.components.BookclubIconButton
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.components.BookclubProgressDial
import com.bookclub.app.ui.components.BookclubRating
import com.bookclub.app.ui.components.BookclubSectionTitle
import com.bookclub.app.ui.components.BookclubTextButton
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubAccent
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.PageBackdrop
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubThemeValues
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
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

        entry.reviewAnnotation?.let { review ->
            Column(
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                modifier = Modifier.testTag("review.section"),
            ) {
                BookclubSectionTitle(copy.text("bookReviewTitle", language))
                NoteCard(
                    text = review.text.orEmpty(),
                    annotation = review,
                    index = -1,
                    accentOverride = BookclubThemeValues.accents.sunset,
                    onClick = {
                        openAudienceDialog(
                            annotationId = review.annotationId,
                            initialAudience = review.audience ?: UserBookAnnotationAudience.Private,
                            initialShared = review.sharedWithCommunity,
                        )
                    },
                )
            }
        }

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
                } else {
                    NoteRows(entry, limit = NOTE_PREVIEW_LIMIT)
                    if (entry.notes.size > NOTE_PREVIEW_LIMIT) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = BookclubSpace.minimumTouchTarget)
                                .testTag("notes.see-all")
                                .clickable(role = Role.Button) { allNotesOpen = true },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                copy.text(
                                    "bookNotesSeeAll",
                                    language,
                                    parameters = mapOf("count" to entry.notes.size.toString()),
                                ),
                                modifier = Modifier.weight(1f),
                                style = BookclubThemeValues.type.labelBold,
                                color = BookclubThemeValues.colors.onSurface,
                            )
                            Icon(
                                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = null,
                                tint = BookclubThemeValues.colors.onSurfaceVariant,
                                modifier = Modifier.size(BookclubIconSize.small),
                            )
                        }
                    }
                }

                BookclubButton(
                    label = copy.text("bookCreateNote", language),
                    onClick = { isComposingNote = true },
                    modifier = Modifier.testTag("note.create"),
                    variant = BookclubButtonVariant.Ghost,
                    size = BookclubButtonSize.Medium,
                    enabled = entry.notesLoaded && !isWorking,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubSectionTitle(title = copy.text("reactionsTitle", language))
            BookclubCard(
                onClick = {
                    actions.openDetail(
                        AppRoute.Reactions(
                            com.bookclub.app.core.product.ReactionsRoute(
                                userBookId = entry.id,
                                initialScope = com.bookclub.app.core.product.ReactionsScope.Yours,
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
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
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
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().testTag("note.composer.kind"),
                        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                    ) {
                        BookclubChip(
                            label = copy.text("bookKindNote", language),
                            selected = !isReviewDraft,
                            onClick = {
                                draftKind = AnnotationKind.NOTE
                                draftNote = draftNote.takeCodePoints(AnnotationKind.NOTE_MAX_CODE_POINTS)
                            },
                        )
                        BookclubChip(
                            label = copy.text("bookKindReview", language),
                            selected = isReviewDraft,
                            onClick = { draftKind = AnnotationKind.REVIEW },
                        )
                    }
                }
                BookclubField(
                    label = copy.text(if (isReviewDraft) "bookKindReview" else "bookNotesTitle", language),
                    placeholder = copy.text(if (isReviewDraft) "bookReviewPlaceholder" else "bookNotePlaceholder", language),
                    value = draftNote,
                    onValueChange = { draftNote = it.takeCodePoints(maxCodePoints) },
                    enabled = !isWorking,
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.testTag("note.composer.text"),
                )
                Text(
                    copy.text(
                        "bookTextCounter",
                        language,
                        parameters = mapOf(
                            "count" to draftNote.codePointCount(0, draftNote.length).toString(),
                            "max" to maxCodePoints.toString(),
                        ),
                    ),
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

    if (allNotesOpen) {
        ModalBottomSheet(
            onDismissRequest = { allNotesOpen = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            modifier = Modifier.testTag("notes.all.sheet"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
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
                NoteRows(entry, limit = null)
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

internal fun perClubSelection(audience: UserBookAnnotationAudience): Set<String> =
    audience.canonicalClubBookIds.toSet().takeIf {
        audience.visibility == UserBookAnnotationVisibility.Club
    } ?: emptySet()

internal fun noteAudienceChipLabel(
    audience: UserBookAnnotationAudience,
    shared: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
): String {
    val isPrivate = audience.visibility == UserBookAnnotationVisibility.Private ||
        audience.visibility == UserBookAnnotationVisibility.Unknown
    val base = when (audience.visibility) {
        UserBookAnnotationVisibility.AllClubs -> copy.text("bookNoteAudienceAllClubs", language)
        UserBookAnnotationVisibility.Private,
        UserBookAnnotationVisibility.Unknown -> copy.text("bookNoteAudienceOnlyMe", language)
        UserBookAnnotationVisibility.Club -> if (audience.canonicalClubBookIds.size == 1) {
            copy.text("bookNoteAudienceOneClub", language)
        } else {
            copy.text(
                "bookNoteAudienceCount",
                language,
                parameters = mapOf("count" to audience.canonicalClubBookIds.size.toString()),
            )
        }
    }
    return if (shared && !isPrivate) base + copy.text("bookNoteAudienceAnonymousSuffix", language) else base
}

internal const val NOTE_PREVIEW_LIMIT = 3

private fun notePrivacyIcon(mode: UserBookAnnotationVisibility): androidx.compose.ui.graphics.vector.ImageVector = when (mode) {
    UserBookAnnotationVisibility.AllClubs -> Icons.Outlined.Public
    UserBookAnnotationVisibility.Private, UserBookAnnotationVisibility.Unknown -> Icons.Outlined.Lock
    UserBookAnnotationVisibility.Club -> Icons.Outlined.Groups
}

@Composable
private fun noteAccent(audience: UserBookAnnotationAudience): BookclubAccent = when (audience.visibility) {
    UserBookAnnotationVisibility.AllClubs -> BookclubThemeValues.accents.moss
    UserBookAnnotationVisibility.Private, UserBookAnnotationVisibility.Unknown -> BookclubThemeValues.accents.cobalt
    UserBookAnnotationVisibility.Club -> BookclubThemeValues.accents.amber
}

@Composable
private fun NoteAudienceChip(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    enabled: Boolean,
    tint: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // A quiet text control in the note's own ink: the audience is a fact about the note, so the
    // note text (not this control) carries the eye. No fill or outline.
    Row(
        modifier = modifier
            .heightIn(min = BookclubSpace.minimumTouchTarget)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { this.contentDescription = contentDescription },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(BookclubIconSize.small))
        Text(label, style = BookclubThemeValues.type.labelSmall, color = tint, modifier = Modifier.weight(1f, fill = false))
        Icon(
            Icons.Outlined.KeyboardArrowDown,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(BookclubIconSize.small),
        )
    }
}

private enum class NoteAudienceEditorMode { OnlyMe, AllClubs, PickClubs }

/** Only me / All clubs / Pick clubs, plus the dependent anonymous book-page switch (hidden for Only me). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NoteAudienceEditorDialog(
    copy: ProductCopy,
    language: ProductLanguage,
    options: List<ClubBookAudienceOption>,
    isLoading: Boolean,
    initialAudience: UserBookAnnotationAudience,
    initialShared: Boolean,
    isApplying: Boolean,
    onApply: (UserBookAnnotationAudience, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var mode by remember(initialAudience) {
        mutableStateOf(
            when (initialAudience.visibility) {
                UserBookAnnotationVisibility.AllClubs -> NoteAudienceEditorMode.AllClubs
                UserBookAnnotationVisibility.Club -> NoteAudienceEditorMode.PickClubs
                UserBookAnnotationVisibility.Private,
                UserBookAnnotationVisibility.Unknown -> NoteAudienceEditorMode.OnlyMe
            },
        )
    }
    var draftClubBookIds by remember(initialAudience) { mutableStateOf(perClubSelection(initialAudience)) }
    var draftShared by remember(initialAudience, initialShared) { mutableStateOf(initialShared) }
    val canApply = !isApplying && when (mode) {
        NoteAudienceEditorMode.PickClubs -> draftClubBookIds.isNotEmpty()
        else -> true
    }

    AlertDialog(
        onDismissRequest = { if (!isApplying) onDismiss() },
        title = { Text(copy.text("bookNoteAudienceTitle", language)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth().testTag("note.audience.mode"),
                    horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                    verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                ) {
                    BookclubChip(
                        label = copy.text("bookNoteAudienceOnlyMe", language),
                        selected = mode == NoteAudienceEditorMode.OnlyMe,
                        onClick = { mode = NoteAudienceEditorMode.OnlyMe },
                    )
                    BookclubChip(
                        label = copy.text("bookNoteAudienceAllClubs", language),
                        selected = mode == NoteAudienceEditorMode.AllClubs,
                        onClick = { mode = NoteAudienceEditorMode.AllClubs },
                    )
                    BookclubChip(
                        label = copy.text("bookNoteAudienceMyClubs", language),
                        selected = mode == NoteAudienceEditorMode.PickClubs,
                        onClick = { mode = NoteAudienceEditorMode.PickClubs },
                    )
                }
                if (mode == NoteAudienceEditorMode.PickClubs) {
                    if (isLoading) {
                        Text(copy.text("bookNoteAudienceLoading", language))
                    } else if (options.isEmpty()) {
                        Text(
                            copy.text("bookNoteAudienceNoClubs", language),
                            color = BookclubThemeValues.colors.onSurfaceVariant,
                        )
                    } else {
                        BookclubTextButton(
                            label = copy.text("bookNoteAudienceSelectAll", language),
                            onClick = { draftClubBookIds = options.map { it.clubBookId }.toSet() },
                            enabled = draftClubBookIds.size < options.size && !isApplying,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        options.forEach { option ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = BookclubSpace.minimumTouchTarget)
                                    .clickable(enabled = !isApplying) {
                                        val next = draftClubBookIds.toMutableSet()
                                        if (option.clubBookId in next) next.remove(option.clubBookId) else next.add(option.clubBookId)
                                        draftClubBookIds = next
                                    }
                                    .padding(vertical = BookclubSpace.micro),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                            ) {
                                Text(
                                    option.clubName,
                                    modifier = Modifier.weight(1f),
                                    style = BookclubThemeValues.type.bodyMedium,
                                )
                                Switch(
                                    checked = option.clubBookId in draftClubBookIds,
                                    onCheckedChange = null,
                                    enabled = !isApplying,
                                )
                            }
                        }
                    }
                }
                if (mode != NoteAudienceEditorMode.OnlyMe) {
                    ShareWithCommunityToggle(
                        checked = draftShared,
                        onCheckedChange = { draftShared = it },
                        identifier = "note.share-community.editor",
                        copy = copy,
                        language = language,
                        enabled = !isApplying,
                    )
                }
            }
        },
        confirmButton = {
            BookclubTextButton(
                label = copy.text("bookNoteAudienceDone", language),
                onClick = {
                    val audience = when (mode) {
                        NoteAudienceEditorMode.OnlyMe -> UserBookAnnotationAudience.Private
                        NoteAudienceEditorMode.AllClubs -> UserBookAnnotationAudience.AllClubs
                        NoteAudienceEditorMode.PickClubs -> UserBookAnnotationAudience.selectedClubs(draftClubBookIds.toList())
                    }
                    onApply(audience, mode != NoteAudienceEditorMode.OnlyMe && draftShared)
                },
                enabled = canApply,
            )
        },
        dismissButton = {
            BookclubTextButton(
                label = copy.text("bookCancel", language),
                onClick = onDismiss,
                enabled = !isApplying,
            )
        },
    )
}

@Composable
private fun FinishedPanel(
    entry: LibraryEntry,
    copy: ProductCopy,
    language: ProductLanguage,
    isWorking: Boolean,
    actions: BookclubActions,
    onCorrect: () -> Unit,
    onDeletePending: () -> Unit,
) {
    BookclubCard(
        contentPadding = BookclubSpace.cardPadding,
        containerColor = BookclubThemeValues.colors.tertiaryTint10,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.Top) {
            Icon(
                Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = BookclubThemeValues.colors.tertiary,
                modifier = Modifier.size(BookclubIconSize.extraLarge),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                Text(copy.text("bookFinishedTitle", language), style = BookclubThemeValues.type.headlineSmall)
                entry.currentRecord?.let { readingDurationText(it, copy, language) }?.let { duration ->
                    Text(
                        copy.text("bookFinishedIn", language, parameters = mapOf("duration" to duration)),
                        style = BookclubThemeValues.type.bodyMedium,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                }
            }
        }
        Text(
            copy.text("bookFinishedEditable", language),
            style = BookclubThemeValues.type.labelSmall,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            if (entry.currentRecord?.confirmationPending == true) {
                BookclubButton(
                    copy.text("bookConfirmImportedReading", language),
                    onClick = {
                        entry.currentRecord.let { actions.confirmImportedReadingRecord(it.id) }
                    },
                    variant = BookclubButtonVariant.Tonal,
                    size = BookclubButtonSize.Medium,
                    enabled = !isWorking,
                )
                BookclubButton(
                    copy.text("bookRejectImportedReading", language),
                    onClick = onDeletePending,
                    variant = BookclubButtonVariant.Ghost,
                    size = BookclubButtonSize.Medium,
                    enabled = !isWorking,
                )
            }
            BookclubButton(
                copy.text("bookReadAgain", language),
                onClick = { actions.startOrResumeReading(entry.id) },
                leadingIcon = Icons.Outlined.Book,
                variant = BookclubButtonVariant.Solid,
                size = BookclubButtonSize.Medium,
                enabled = !isWorking,
            )
            BookclubButton(
                copy.text("bookDidNotFinish", language),
                onClick = onCorrect,
                leadingIcon = Icons.Outlined.Replay,
                variant = BookclubButtonVariant.Ghost,
                size = BookclubButtonSize.Medium,
                enabled = !isWorking,
            )
        }
    }
}

@Composable
private fun ReadingHistoryRow(
    entry: LibraryEntry,
    record: ReadingRecord,
    index: Int,
    copy: ProductCopy,
    language: ProductLanguage,
    onDelete: () -> Unit,
    onConfirm: (() -> Unit)?,
) {
    val period = readingPeriod(record, index + 1, copy, language)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = BookclubSpace.cardPadding, vertical = BookclubSpace.stackSm),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            Text(period, style = BookclubThemeValues.type.labelBold)
            Text(
                historyDetail(record, entry.pageCount, copy, language),
                style = BookclubThemeValues.type.labelSmall,
                color = BookclubThemeValues.colors.onSurfaceVariant,
                maxLines = 2,
            )
            if (record.confirmationPending && onConfirm != null) {
                BookclubButton(
                    copy.text("bookConfirmImportedReading", language),
                    onClick = onConfirm,
                    variant = BookclubButtonVariant.Text,
                    size = BookclubButtonSize.Small,
                    fullWidth = false,
                    modifier = Modifier.heightIn(min = BookclubSpace.minimumTouchTarget),
                )
            }
        }
        BookclubIconButton(
            icon = Icons.Outlined.Close,
            contentDescription = copy.text(
                "bookDeleteReadingAction",
                language,
                parameters = mapOf("period" to period),
            ),
            onClick = onDelete,
            tint = BookclubThemeValues.colors.error,
        )
    }
}

@Composable
fun BookSheet(
    sheet: ProductSheet,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    when (sheet) {
        is ProductSheet.Page -> {
            val entry = state.product.library.entries.firstOrNull { it.id == sheet.userBookId }
            if (entry == null) {
                SheetColumn {
                    BookclubNotice(copy.text("bookLoadFailed", language), true)
                    BookclubButton(copy.text("bookCancel", language), actions.dismissSheet, variant = BookclubButtonVariant.Text)
                }
            } else {
                PageSheet(entry, state, copy, language, actions)
            }
        }
        is ProductSheet.NoteEditor -> {
            val entry = state.product.library.entries.firstOrNull { it.id == sheet.userBookId }
            if (entry == null) {
                SheetColumn {
                    BookclubNotice(copy.text("bookLoadFailed", language), true)
                    BookclubButton(copy.text("bookCancel", language), actions.dismissSheet, variant = BookclubButtonVariant.Text)
                }
            } else {
                ClubVaultNoteEditorSheet(sheet, entry, state, copy, language, actions)
            }
        }
        is ProductSheet.DeleteReading -> {
            val entry = state.product.library.entries.firstOrNull { it.id == sheet.userBookId }
            val record = entry?.history?.firstOrNull { it.id == sheet.readingRecordId }
            val period = record?.let { readingPeriod(it, 1, copy, language) }
                ?: copy.text("bookReadingHistoryTitle", language)
            SheetColumn {
                Text(
                    copy.text("bookDeleteReadingTitle", language, parameters = mapOf("period" to period)),
                    style = BookclubThemeValues.type.headlineMedium,
                )
                Text(copy.text("bookDeleteReadingBody", language), style = BookclubThemeValues.type.bodyMedium)
                entry?.let { state.product.library.operationErrors[it.id] }?.let { BookclubNotice(it, true) }
                BookclubButton(
                    copy.text("bookDeleteReadingConfirm", language),
                    onClick = { actions.deleteReading(sheet.userBookId, sheet.readingRecordId) },
                    variant = BookclubButtonVariant.Danger,
                    isLoading = sheet.userBookId in state.product.library.mutatingIds,
                )
                BookclubButton(copy.text("bookCancel", language), actions.dismissSheet, variant = BookclubButtonVariant.Text)
            }
        }
        is ProductSheet.RemoveBook -> {
            SheetColumn {
                Text(copy.text("bookRemoveTitle", language), style = BookclubThemeValues.type.headlineMedium)
                Text(copy.text("bookRemoveBody", language), style = BookclubThemeValues.type.bodyMedium)
                state.product.library.operationErrors[sheet.userBookId]?.let { BookclubNotice(it, true) }
                BookclubButton(
                    copy.text("bookRemoveConfirm", language),
                    onClick = { actions.removeBook(sheet.userBookId) },
                    variant = BookclubButtonVariant.Danger,
                    isLoading = sheet.userBookId in state.product.library.mutatingIds,
                )
                BookclubButton(copy.text("bookCancel", language), actions.dismissSheet, variant = BookclubButtonVariant.Text)
            }
        }
        else -> Unit
    }
}

private enum class ClubVaultNoteAudienceMode { AllClubs, Private, PerClub }

@Composable
private fun ClubVaultNoteEditorSheet(
    sheet: ProductSheet.NoteEditor,
    entry: LibraryEntry,
    state: BookclubUiState,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    var draft by remember(sheet) { mutableStateOf("") }
    var mode by remember(sheet) { mutableStateOf(ClubVaultNoteAudienceMode.AllClubs) }
    var selectedClubBookIds by remember(sheet) { mutableStateOf(setOf(sheet.clubBookId)) }
    var audienceSeeded by remember(sheet) { mutableStateOf(false) }
    var observedSaveInFlight by remember(sheet) { mutableStateOf(false) }
    var submittedText by remember(sheet) { mutableStateOf<String?>(null) }
    var confirmingDiscard by remember(sheet) { mutableStateOf(false) }
    val options = state.product.library.annotationAudienceOptions[sheet.userBookId].orEmpty()
    val audienceLoading = sheet.userBookId in state.product.library.annotationAudienceLoadingIds
    val isSaving = sheet.userBookId in state.product.library.mutatingIds
    val operationError = state.product.library.operationErrors[sheet.userBookId]
    val audience = when (mode) {
        ClubVaultNoteAudienceMode.AllClubs -> UserBookAnnotationAudience.AllClubs
        ClubVaultNoteAudienceMode.Private -> UserBookAnnotationAudience.Private
        ClubVaultNoteAudienceMode.PerClub -> selectedClubBookIds.takeIf { it.isNotEmpty() }?.let {
            UserBookAnnotationAudience.selectedClubs(it.toList())
        }
    }
    val trimmed = draft.trim()
    val canSave = trimmed.isNotEmpty() && trimmed.codePointCount(0, trimmed.length) <= AnnotationKind.NOTE_MAX_CODE_POINTS &&
        audience != null && !isSaving && !audienceLoading

    LaunchedEffect(options, audienceLoading, sheet.clubBookId) {
        if (!audienceSeeded && (!audienceLoading || options.any { it.clubBookId == sheet.clubBookId })) {
            val defaultAudience = defaultClubVaultNoteAudience(options, sheet.clubBookId)
            mode = if (defaultAudience.visibility == UserBookAnnotationVisibility.Club) {
                ClubVaultNoteAudienceMode.PerClub
            } else {
                ClubVaultNoteAudienceMode.AllClubs
            }
            selectedClubBookIds = defaultAudience.canonicalClubBookIds.toSet()
            audienceSeeded = true
        }
    }
    LaunchedEffect(draft) {
        actions.setNoteEditorDraftDirty(draft.isNotBlank())
    }
    LaunchedEffect(isSaving, submittedText, operationError) {
        if (isSaving) {
            observedSaveInFlight = true
        } else if (observedSaveInFlight && submittedText != null && operationError == null) {
            actions.dismissSheet()
        }
    }
    LaunchedEffect(operationError) {
        if (operationError != null) submittedText = null
    }

    fun dismissOrConfirm() {
        if (draft.isBlank()) actions.dismissSheet() else confirmingDiscard = true
    }

    SheetColumn {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            Text(copy.text("clubVaultAddNote", language), style = BookclubThemeValues.type.headlineMedium)
            Text(
                copy.text("bookNoteAudienceTitle", language),
                style = BookclubThemeValues.type.labelBold,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        }
        BookclubCard(contentPadding = BookclubSpace.cardPadding) {
            Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm), verticalAlignment = Alignment.Top) {
                BookclubCover(entry.book.title, entry.book.normalizedCoverUrl, width = BookclubCoverMetric.smallWidth)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                    Text(entry.book.title, style = BookclubThemeValues.type.headlineSmall)
                    Text(
                        entry.book.authorLine,
                        style = BookclubThemeValues.type.bodyMedium,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        ) {
            BookclubChip(
                label = copy.text("bookNoteAudienceAllClubs", language),
                selected = mode == ClubVaultNoteAudienceMode.AllClubs,
                onClick = { mode = ClubVaultNoteAudienceMode.AllClubs },
            )
            BookclubChip(
                label = copy.text("bookNoteAudiencePrivate", language),
                selected = mode == ClubVaultNoteAudienceMode.Private,
                onClick = { mode = ClubVaultNoteAudienceMode.Private },
            )
            BookclubChip(
                label = copy.text("bookNoteAudiencePerClub", language),
                selected = mode == ClubVaultNoteAudienceMode.PerClub,
                onClick = { mode = ClubVaultNoteAudienceMode.PerClub },
            )
        }
        if (mode == ClubVaultNoteAudienceMode.PerClub) {
            if (audienceLoading) {
                Text(copy.text("bookNoteAudienceLoading", language), style = BookclubThemeValues.type.bodyMedium)
            } else if (options.isEmpty()) {
                BookclubNotice(copy.text("bookNoteAudienceNoClubs", language), true)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                    options.forEach { option ->
                        BookclubChip(
                            label = option.clubName,
                            selected = option.clubBookId in selectedClubBookIds,
                            onClick = {
                                selectedClubBookIds = if (option.clubBookId in selectedClubBookIds) {
                                    selectedClubBookIds - option.clubBookId
                                } else {
                                    selectedClubBookIds + option.clubBookId
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            allowsMultiline = true,
                            fillsWidth = true,
                        )
                    }
                }
            }
        }
        BookclubField(
            label = copy.text("bookNotesTitle", language),
            placeholder = copy.text("bookNotePlaceholder", language),
            value = draft,
            onValueChange = { draft = it.takeCodePoints(AnnotationKind.NOTE_MAX_CODE_POINTS) },
            enabled = !isSaving,
            minLines = 4,
            maxLines = 8,
        )
        operationError?.let { BookclubNotice(it, true) }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BookclubTextButton(copy.text("bookCancel", language), ::dismissOrConfirm)
            BookclubButton(
                copy.text("bookNoteSave", language),
                onClick = {
                    audience?.let {
                        submittedText = trimmed
                        actions.setBookNotesAudience(sheet.userBookId, entry.notes + trimmed, it, false)
                    }
                },
                enabled = canSave,
                isLoading = isSaving,
                size = BookclubButtonSize.Medium,
                fullWidth = false,
            )
        }
    }

    if (confirmingDiscard) {
        AlertDialog(
            onDismissRequest = { confirmingDiscard = false },
            title = { Text(copy.text("bookNoteDiscardTitle", language)) },
            text = { Text(copy.text("bookNoteDiscardBody", language)) },
            confirmButton = {
                TextButton(onClick = { confirmingDiscard = false; actions.dismissSheet() }) {
                    Text(copy.text("bookNoteDiscard", language))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmingDiscard = false }) {
                    Text(copy.text("bookCancel", language))
                }
            },
        )
    }
}

@Composable
private fun PageSheet(
    entry: LibraryEntry,
    state: BookclubUiState,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    val maximum = entry.pageCount.coerceAtLeast(1)
    var page by remember(entry.id, entry.currentPage) { mutableFloatStateOf(entry.currentPage.toFloat()) }
    val current = page.roundToInt().coerceIn(0, maximum)
    val isSaving = entry.id in state.product.library.mutatingIds
    var readAt by remember(entry.id) { mutableStateOf<PartialDate?>(PartialDate.today()) }
    SheetColumn {
        Column {
            Text(
                copy.text(if (entry.currentRecord == null) "bookStartPrompt" else "bookUpdatePrompt", language),
                style = BookclubThemeValues.type.headlineSmall,
            )
            Text(
                entry.book.title,
                style = BookclubThemeValues.type.labelSmall,
                color = BookclubThemeValues.colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(current.toString(), modifier = Modifier.testTag("reading.progress.value"), style = BookclubThemeValues.type.displayLarge)
            Text("/ ${entry.pageCount}", style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            BookclubButton(
                label = copy.text("bookFinishAction", language),
                onClick = { actions.updateBookPage(entry.id, entry.pageCount, true, readAt) },
                variant = BookclubButtonVariant.Text,
                size = BookclubButtonSize.Small,
                fullWidth = false,
                enabled = !entry.isFinished && !isSaving,
                modifier = Modifier.heightIn(min = BookclubSpace.minimumTouchTarget),
            )
        }
        Slider(
            value = page,
            onValueChange = { page = it },
            valueRange = 0f..maximum.toFloat(),
            enabled = !isSaving,
            colors = SliderDefaults.colors(
                thumbColor = BookclubThemeValues.colors.tertiary,
                activeTrackColor = BookclubThemeValues.colors.tertiary,
                inactiveTrackColor = BookclubThemeValues.colors.tertiaryTint16,
            ),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.pageJumpGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            bookPageJumpOffsets.forEach { jump ->
                BookclubButton(
                    label = if (jump > 0) "+$jump" else jump.toString(),
                    onClick = { page = pageAfterJump(current, jump, maximum).toFloat() },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = BookclubSpace.minimumTouchTarget),
                    variant = BookclubButtonVariant.Ghost,
                    size = BookclubButtonSize.Small,
                    fullWidth = true,
                    enabled = !isSaving,
                    accent = if (jump > 0) {
                        BookclubThemeValues.colors.tertiary
                    } else {
                        BookclubThemeValues.colors.error
                    },
                )
            }
        }
        BookclubPartialDatePicker(
            title = copy.text("bookPageReadDateLabel", language),
            unknownLabel = copy.text("partialDateReadingDateUnknown", language),
            copy = copy,
            language = language,
            identifier = "reading.progress.read-date",
            value = readAt,
            onValueChange = { readAt = it },
            enabled = !isSaving,
        )
        BookclubButton(
            copy.text("bookSavePage", language),
            onClick = { actions.updateBookPage(entry.id, current, !entry.isFinished && current >= entry.pageCount, readAt) },
            modifier = Modifier.testTag("reading.progress.save"),
            enabled = !isSaving,
            isLoading = isSaving,
        )
    }
}

@Composable
private fun SheetColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(BookclubSpace.containerMargin),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
    ) {
        content()
        Spacer(Modifier.height(BookclubSpace.s2))
    }
}

internal sealed interface BookMenuAction {
    data class Move(val transition: ReadingTransition) : BookMenuAction
    data object ReadAgain : BookMenuAction
    data object DidNotFinish : BookMenuAction
    data object StartAgain : BookMenuAction
}

internal val bookPageJumpOffsets = listOf(-10, -5, -1, 1, 5, 10)

internal fun pageAfterJump(page: Int, jump: Int, maximum: Int): Int =
    (page + jump).coerceIn(0, maximum.coerceAtLeast(0))

internal fun bookMenuActions(
    entry: LibraryEntry,
    hasPendingCompletionCorrection: Boolean = false,
): List<BookMenuAction> = when (entry.status) {
    ReadingStatus.Reading -> listOf(
        BookMenuAction.Move(ReadingTransition.Pause),
        BookMenuAction.Move(ReadingTransition.Complete),
        BookMenuAction.Move(ReadingTransition.Abandon),
    )
    ReadingStatus.Paused -> listOf(
        BookMenuAction.Move(ReadingTransition.Resume),
        BookMenuAction.Move(ReadingTransition.Complete),
        BookMenuAction.Move(ReadingTransition.Abandon),
    )
    ReadingStatus.Completed -> listOf(BookMenuAction.ReadAgain, BookMenuAction.DidNotFinish)
    ReadingStatus.Abandoned -> listOf(BookMenuAction.StartAgain)
    null, ReadingStatus.Unknown -> if (hasPendingCompletionCorrection) {
        listOf(BookMenuAction.DidNotFinish)
    } else {
        emptyList()
    }
}

internal fun bookMenuShowsRemoveSeparator(actions: List<BookMenuAction>): Boolean = actions.isNotEmpty()

private fun bookMenuLabel(action: BookMenuAction, copy: ProductCopy, language: ProductLanguage): String = copy.text(
    when (action) {
        is BookMenuAction.Move -> when (action.transition) {
            ReadingTransition.Complete -> "bookFinishAction"
            ReadingTransition.Pause -> "bookPause"
            ReadingTransition.Resume -> "bookResume"
            ReadingTransition.Abandon -> "bookAbandon"
            ReadingTransition.Reset -> "bookRestart"
        }
        BookMenuAction.ReadAgain -> "bookReadAgain"
        BookMenuAction.DidNotFinish -> "bookDidNotFinish"
        BookMenuAction.StartAgain -> "bookStartAgain"
    },
    language,
)

private fun bookMenuIcon(action: BookMenuAction) = when (action) {
    is BookMenuAction.Move -> when (action.transition) {
        ReadingTransition.Complete -> Icons.Outlined.CheckCircle
        ReadingTransition.Pause -> Icons.Outlined.Pause
        ReadingTransition.Resume -> Icons.Outlined.PlayArrow
        ReadingTransition.Abandon -> Icons.Outlined.StopCircle
        ReadingTransition.Reset -> Icons.Outlined.Replay
    }
    BookMenuAction.ReadAgain,
    BookMenuAction.DidNotFinish,
    BookMenuAction.StartAgain -> Icons.Outlined.Replay
}

private fun statusLabel(entry: LibraryEntry, copy: ProductCopy, language: ProductLanguage): String = copy.text(
    when (entry.status) {
        ReadingStatus.Reading -> "bookStatusReading"
        ReadingStatus.Paused -> "bookStatusPaused"
        ReadingStatus.Completed -> "bookStatusFinished"
        ReadingStatus.Abandoned -> "bookStatusAbandoned"
        null, ReadingStatus.Unknown -> "bookStatusWantToRead"
    },
    language,
)

private fun bookCategory(entry: LibraryEntry, copy: ProductCopy, language: ProductLanguage): String? {
    val category = entry.book.mainCategory ?: entry.book.categories.firstOrNull() ?: return null
    val subject = category.substringAfterLast('/').trim().ifBlank { null } ?: return null
    return copy.libraryCategoryLabel(subject, language)
}

private fun connectedClub(entry: LibraryEntry, state: BookclubUiState): Club? {
    for (club in state.product.library.clubs) {
        val snapshot = state.product.clubs.snapshots[club.id] ?: continue
        val clubBook = snapshot.books.firstOrNull {
            it.book.source == entry.book.source &&
                (it.book.id == entry.book.id ||
                    (!it.book.externalId.isNullOrBlank() && it.book.externalId == entry.book.externalId))
        } ?: continue
        val viewerId = club.viewerMembership?.id
        if (viewerId != null && snapshot.readings.any {
                it.clubMembershipId == viewerId &&
                    it.clubBookId == clubBook.id &&
                    !it.isPending &&
                    it.outcome != "withdrawn"
            }
        ) return club
    }
    return null
}

private fun readingPeriod(
    record: ReadingRecord,
    fallbackIndex: Int,
    copy: ProductCopy,
    language: ProductLanguage,
): String {
    val instant = listOf(record.startedAt, record.completedAt, record.updatedAt)
        .firstNotNullOfOrNull { value -> value?.let { runCatching { Instant.parse(it) }.getOrNull() } }
    if (instant == null) {
        return copy.text("bookPreviousReading", language, parameters = mapOf("number" to fallbackIndex.toString()))
    }
    val locale = if (language == ProductLanguage.PortugueseBR) Locale.forLanguageTag("pt-BR") else Locale.US
    return DateTimeFormatter.ofPattern("MMMM yyyy", locale)
        .format(instant.atZone(ZoneId.systemDefault()))
}

private fun historyDetail(
    record: ReadingRecord,
    fallbackTotal: Int,
    copy: ProductCopy,
    language: ProductLanguage,
): String {
    val status = copy.text(
        when (record.readingStatus) {
            ReadingStatus.Reading -> "bookStatusReading"
            ReadingStatus.Paused -> "bookStatusPaused"
            ReadingStatus.Completed -> "bookStatusFinished"
            ReadingStatus.Abandoned -> "bookStatusAbandoned"
            ReadingStatus.Unknown -> "bookStatusNotStarted"
        },
        language,
    )
    val pages = copy.text(
        "bookReadingPages",
        language,
        parameters = mapOf(
            "page" to record.currentPage.toString(),
            "total" to (record.pageCount.takeIf { it > 0 } ?: fallbackTotal).toString(),
        ),
    )
    return buildList {
        add(status)
        readingDurationText(record, copy, language)?.let { duration ->
            add(
                copy.text(
                    "bookFinishedIn",
                    language,
                    parameters = mapOf("duration" to duration),
                )
            )
        }
        add(pages)
    }.joinToString(" · ")
}

private fun readingDurationText(
    record: ReadingRecord,
    copy: ProductCopy,
    language: ProductLanguage,
): String? {
    if (record.readingStatus != ReadingStatus.Completed) return null
    val start = record.startedAt?.let { runCatching { Instant.parse(it) }.getOrNull() }
    val end = record.completedAt?.let { runCatching { Instant.parse(it) }.getOrNull() }
    if (start == null || end == null) return null
    val minutes = (Duration.between(start, end).seconds.coerceAtLeast(0) / 60.0)
        .roundToInt()
        .coerceAtLeast(1)
    return when {
        minutes < 60 -> copy.text("bookDurationMinutes", language, parameters = mapOf("count" to minutes.toString()))
        minutes < 1440 -> copy.text("bookDurationHours", language, parameters = mapOf("count" to (minutes / 60).coerceAtLeast(1).toString()))
        else -> copy.text("bookDurationDays", language, parameters = mapOf("count" to (minutes / 1440).coerceAtLeast(1).toString()))
    }
}

internal fun finishStatsFor(entry: LibraryEntry): BookclubCompletionStats =
    BookclubCompletionStats(
        pagesRead = entry.currentPage.coerceAtLeast(0),
        durationDays = entry.currentRecord?.let { record ->
            val start = record.startedAt?.let { runCatching { Instant.parse(it) }.getOrNull() }
            val end = record.completedAt?.let { runCatching { Instant.parse(it) }.getOrNull() }
            if (start == null || end == null) {
                null
            } else {
                Duration.between(start, end).toDays().toInt().coerceAtLeast(1)
            }
        },
    )

private fun pageLineForBook(copy: ProductCopy, language: ProductLanguage, page: Int, total: Int): String = copy.text(
    "homePageOf",
    language,
    parameters = mapOf("page" to page.toString(), "total" to total.toString()),
)

@Composable
internal fun PersonalBookLoadingState(label: String) {
    val type = BookclubThemeValues.type
    Column(
        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackLg),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd), verticalAlignment = Alignment.Top) {
            BookclubSkeletonCover(BookclubCoverMetric.largeWidth)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                BookclubSkeletonLine(type.headlineMedium)
                BookclubSkeletonLine(type.headlineMedium)
                BookclubSkeletonLine(type.bodyMedium)
                BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6 * 2)
                Box(Modifier.size(width = BookclubSpace.s6 * 2, height = BookclubSpace.badgeHeight).background(BookclubThemeValues.colors.surfaceContainerHigh, RoundedCornerShape(BookclubRadius.pill)))
            }
        }
        BookclubCard(contentPadding = BookclubSpace.cardPadding) {
            Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.CenterVertically) {
                BookclubSkeletonCircle(BookclubSpace.readingDial)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                    BookclubSkeletonLine(type.headlineSmall)
                    BookclubSkeletonLine(type.bodyMedium, width = BookclubSpace.s6 * 2)
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubSkeletonLine(type.headlineLarge, width = BookclubSpace.s6 * 3)
            Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                repeat(5) {
                    Box(Modifier.size(BookclubSpace.minimumTouchTarget).background(BookclubThemeValues.colors.surfaceContainerHigh, RoundedCornerShape(BookclubRadius.small)))
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubSkeletonLine(type.headlineLarge, width = BookclubSpace.s6 * 2)
            BookclubCard(contentPadding = BookclubSpace.cardPadding) {
                BookclubSkeletonLine(type.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm), verticalAlignment = Alignment.CenterVertically) {
                    BookclubSkeletonLine(type.bodyMedium, Modifier.weight(1f))
                    BookclubSkeletonCircle(BookclubSpace.minimumTouchTarget)
                }
            }
        }
    }
}
