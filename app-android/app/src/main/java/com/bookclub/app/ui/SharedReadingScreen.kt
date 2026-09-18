package com.bookclub.app.ui

import com.bookclub.app.ui.theme.BookclubRadius
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import com.bookclub.app.ui.components.BookclubSectionTitle
import com.bookclub.app.ui.components.BookclubSkeletonCircle
import com.bookclub.app.ui.components.BookclubSkeletonCover
import com.bookclub.app.ui.components.BookclubSkeletonLine
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.ClubBook
import com.bookclub.app.core.product.LibraryEntry
import com.bookclub.app.core.product.ReadingRecord
import com.bookclub.app.core.product.ReadingStatus
import com.bookclub.app.core.product.SharedReadingRound
import com.bookclub.app.ui.components.BookclubBackHeader
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubCompletionBurst
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.PageBackdrop
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
fun SharedReadingScreen(
    clubId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val clubs = state.product.clubs
    val snapshot = clubs.snapshots[clubId]
    val rounds = clubs.sharedReadingRounds[clubId].orEmpty()
    val currentRound = rounds.firstOrNull { it.state == "active" }
        ?: rounds.firstOrNull { it.state == "scheduled" }
        ?: rounds.firstOrNull { it.state != "finalized" }
    val finalizedRounds = rounds.filter { it.state == "finalized" }
    val retainedBookIds = rounds.mapTo(mutableSetOf(), SharedReadingRound::clubBookId)
    val eligibleBooks = snapshot?.books.orEmpty().filter {
        it.state == "available" && it.id !in retainedBookIds
    }
    val canManage = snapshot?.club?.let { it.isOpen && it.canManage } == true
    val isLoading = clubId in clubs.sharedReadingLoadingClubIds
    val isInitialLoading = clubId !in clubs.sharedReadingRounds && clubs.sharedReadingErrors[clubId] == null
    val isMutating = clubs.isMutating

    var showingSetup by remember(clubId) { mutableStateOf(false) }
    var pendingBookId by remember(clubId) { mutableStateOf<String?>(null) }
    LaunchedEffect(rounds, pendingBookId) {
        if (pendingBookId != null && rounds.any { it.clubBookId == pendingBookId }) {
            showingSetup = false
            pendingBookId = null
        }
    }
    var editingRound by remember(clubId) { mutableStateOf<SharedReadingRound?>(null) }
    var observedRounds by remember(clubId) { mutableStateOf<List<SharedReadingRound>?>(null) }
    var celebratedRoundIds by remember(clubId) { mutableStateOf(emptySet<String>()) }
    var completion by remember(clubId) { mutableStateOf<SharedReadingCompletion?>(null) }

    LaunchedEffect(rounds, clubId in clubs.sharedReadingRounds) {
        if (clubId !in clubs.sharedReadingRounds) return@LaunchedEffect

        val previousRounds = observedRounds
        if (previousRounds != null) {
            val newlyFinalized = rounds.firstOrNull { updated ->
                sharedReadingDidFinalize(
                    previousState = previousRounds.firstOrNull { it.id == updated.id }?.state,
                    currentState = updated.state,
                ) && updated.id !in celebratedRoundIds
            }
            if (newlyFinalized != null) {
                celebratedRoundIds = celebratedRoundIds + newlyFinalized.id
                completion = SharedReadingCompletion(
                    clubName = snapshot?.club?.visibleName
                        ?: copy.text("clubRestrictedFallback", language),
                    bookTitle = snapshot?.books
                        ?.firstOrNull { it.id == newlyFinalized.clubBookId }
                        ?.book
                        ?.title
                        ?: copy.text("sharedReadingBookFallback", language),
                    finishedDate = formatSharedDate(
                        newlyFinalized.finalizedAt ?: newlyFinalized.deadlineAt,
                        language,
                    ),
                )
            }
        }
        observedRounds = rounds
    }

    LaunchedEffect(clubId) {
        actions.loadClub(clubId, false)
        actions.loadSharedReadingRounds(clubId)
    }

    BookclubPage(
        flow = BookclubPageFlow.Page,
        backdrop = PageBackdrop.Literary,
        isRefreshing = isLoading && !isInitialLoading,
        onRefresh = { actions.loadSharedReadingRounds(clubId) },
        bottomPadding = BookclubSpace.s1,
    ) {
        BookclubBackHeader(copy.text("backAction", language), actions.closeDetail)
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackLg)) {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                Text(
                    copy.text("sharedReadingTitle", language),
                    style = BookclubThemeValues.type.headlineMedium,
                )
                Text(
                    copy.text("sharedReadingSubtitle", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }

            if (isInitialLoading) {
                SharedReadingLoadingState(copy.text("sharedReadingLoading", language), canManage)
            } else {
                clubs.sharedReadingErrors[clubId]?.let { error ->
                    BookclubNotice(error, true)
                }

                if (currentRound != null) {
                    SharedRoundCard(
                        round = currentRound,
                        books = snapshot?.books.orEmpty(),
                        library = state.product.library.entries,
                        viewerMembershipId = snapshot?.club?.viewerMembership?.id,
                        allowsReadingImport = snapshot?.club?.allowsReadingImport ?: true,
                        canManage = canManage,
                        isMutating = isMutating,
                        copy = copy,
                        language = language,
                        actions = actions,
                        clubId = clubId,
                        onEdit = { editingRound = it },
                    )
                } else if (clubs.sharedReadingErrors[clubId] == null) {
                    BookclubCard {
                        Text(
                            copy.text("sharedReadingNoRound", language),
                            color = BookclubThemeValues.colors.onSurfaceVariant,
                        )
                    }
                }

                if (canManage && currentRound == null) {
                    if (eligibleBooks.isEmpty()) {
                        BookclubNotice(copy.text("sharedReadingNoEligibleBooks", language), false)
                    } else {
                        Button(
                            onClick = { showingSetup = true },
                            enabled = !isMutating,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(copy.text("sharedReadingChoose", language))
                        }
                    }
                }

                if (finalizedRounds.isNotEmpty()) {
                    BookclubSectionTitle(copy.text("sharedReadingHistory", language))
                    finalizedRounds.forEach { round ->
                        SharedReadingHistoryRow(
                            round = round,
                            books = snapshot?.books.orEmpty(),
                            copy = copy,
                            language = language,
                        )
                    }
                }
            }
        }
    }

    if (showingSetup) {
        SharedReadingSetupDialog(
            books = eligibleBooks,
            defaultDuration = snapshot?.club?.sharedReadingDurationDays ?: 30,
            isMutating = isMutating,
            copy = copy,
            language = language,
            error = clubs.sharedReadingErrors[clubId],
            onConfirm = { book, startsAt, duration ->
                pendingBookId = book.id
                actions.createSharedReadingRound(clubId, book.id, startsAt, duration)
            },
            onDismiss = { showingSetup = false; pendingBookId = null },
        )
    }

    editingRound?.let { round ->
        SharedReadingScheduleDialog(
            round = round,
            isMutating = isMutating,
            copy = copy,
            language = language,
            onConfirm = { startsAt, duration ->
                actions.patchSharedReadingRound(clubId, round.id, startsAt, duration)
                editingRound = null
            },
            onDismiss = { editingRound = null },
        )
    }

    completion?.let { recap ->
        SharedReadingCompletionDialog(
            completion = recap,
            copy = copy,
            language = language,
            onDismiss = { completion = null },
        )
    }
}

internal fun sharedReadingDidFinalize(previousState: String?, currentState: String): Boolean =
    currentState == "finalized" && previousState != "finalized"

private data class SharedReadingCompletion(
    val clubName: String,
    val bookTitle: String,
    val finishedDate: String,
)

@Composable
private fun SharedReadingCompletionDialog(
    completion: SharedReadingCompletion,
    copy: ProductCopy,
    language: ProductLanguage,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Box(
            Modifier
                .widthIn(max = com.bookclub.app.ui.theme.BookclubCompletion.cardWidth)
                .padding(vertical = BookclubSpace.s6 * 2),
        ) {
            BookclubCard(contentPadding = BookclubSpace.cardPaddingLg) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
                ) {
                    Icon(
                        Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        tint = BookclubThemeValues.colors.tertiary,
                    )
                    Text(
                        copy.text("sharedReadingCompletionTitle", language),
                        style = BookclubThemeValues.type.headlineMedium,
                        color = BookclubThemeValues.colors.onSurface,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                    SharedReadingCompletionFact(
                        label = copy.text("clubNameLabel", language),
                        value = completion.clubName,
                    )
                    SharedReadingCompletionFact(
                        label = copy.text("sharedReadingBookSection", language),
                        value = completion.bookTitle,
                    )
                    Text(
                        copy.text(
                            "sharedReadingFinished",
                            language,
                            parameters = mapOf("date" to completion.finishedDate),
                        ),
                        style = BookclubThemeValues.type.labelSmall,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                    BookclubButton(
                        label = copy.text("sharedReadingCompletionDone", language),
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                        size = BookclubButtonSize.Medium,
                    )
                }
            }
            BookclubCompletionBurst(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(top = BookclubSpace.s2)
                    .height(BookclubSpace.s6),
            )
        }
    }
}

@Composable
private fun SharedReadingCompletionFact(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
        Text(
            label,
            style = BookclubThemeValues.type.labelSmall,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        Text(
            value,
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurface,
        )
    }
}

@Composable
private fun SharedRoundCard(
    round: SharedReadingRound,
    books: List<ClubBook>,
    library: List<LibraryEntry>,
    viewerMembershipId: String?,
    allowsReadingImport: Boolean,
    canManage: Boolean,
    isMutating: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    clubId: String,
    onEdit: (SharedReadingRound) -> Unit,
) {
    val viewerReading = round.readings.firstOrNull {
        it.clubMembershipId == viewerMembershipId && it.outcome == null
    }
    val roundBook = books.firstOrNull { it.id == round.clubBookId }
    val localBook = roundBook?.let { target ->
        library.firstOrNull {
            it.book.source == target.book.source &&
                (it.book.id == target.book.id ||
                    (!target.book.externalId.isNullOrBlank() &&
                        target.book.externalId == it.book.externalId))
        }
    }
    val deadlinePassed = parseInstant(round.deadlineAt)?.isBefore(Instant.now()) == true

    BookclubCard {
        Text(
            when (round.state) {
                "active" -> copy.text("sharedReadingNow", language)
                "scheduled" -> copy.text("sharedReadingStartsSoon", language)
                else -> copy.text("sharedReadingStateUnavailable", language)
            },
            color = BookclubThemeValues.colors.primary,
        )
        Text(
            books.firstOrNull { it.id == round.clubBookId }?.book?.title
                ?: copy.text("sharedReadingBookFallback", language),
            style = BookclubThemeValues.type.headlineSmall,
        )
        Text(
            copy.text(
                "sharedReadingDeadline",
                language,
                parameters = mapOf("date" to formatSharedDate(round.deadlineAt, language)),
            ),
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )

        if (canManage) {
            SharedRoundManagerActions(
                round = round,
                isMutating = isMutating,
                copy = copy,
                language = language,
                onEdit = { onEdit(round) },
                onAction = { action, days ->
                    actions.sharedReadingRoundAction(clubId, round.id, action, days)
                },
            )
        }

        if (round.state == "active") {
            when (viewerReading?.lifecycle) {
                "pending" -> PendingReadingSelection(
                    round = round,
                    readingId = viewerReading.id,
                    books = books,
                    library = library,
                    allowsReadingImport = allowsReadingImport,
                    deadlinePassed = deadlinePassed,
                    isMutating = isMutating,
                    copy = copy,
                    language = language,
                    onSelect = { selection, recordId ->
                        actions.selectPendingClubReading(
                            clubId,
                            viewerReading.id,
                            selection,
                            recordId,
                        )
                    },
                )
                "suspended" -> BookclubNotice(
                    copy.text("sharedReadingSuspended", language),
                    false,
                )
                else -> Unit
            }
        }

        if (viewerReading?.lifecycle != "pending" && viewerReading?.lifecycle != "suspended") {
            localBook?.let { entry ->
                OutlinedButton(
                    onClick = { actions.openDetail(AppRoute.PersonalBook(entry.id)) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isMutating,
                ) {
                    Text(copy.text("clubVaultOpenLibrary", language))
                }
            }
        }
    }
}

@Composable
private fun SharedRoundManagerActions(
    round: SharedReadingRound,
    isMutating: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onEdit: () -> Unit,
    onAction: (String, Int?) -> Unit,
) {
    if (round.state == "scheduled") {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            OutlinedButton(onClick = onEdit, enabled = !isMutating) {
                Text(copy.text("sharedReadingEditSchedule", language))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                if (canStartSharedReadingRound(round)) {
                    OutlinedButton(
                        onClick = { onAction("start", null) },
                        enabled = !isMutating,
                    ) {
                        Text(copy.text("sharedReadingStartNow", language))
                    }
                }
                OutlinedButton(
                    onClick = { onAction("cancel", null) },
                    enabled = !isMutating,
                ) {
                    Text(copy.text("sharedReadingCancelRound", language))
                }
            }
        }
    } else if (round.state == "active") {
        var showingExtensions by remember(round.id) { mutableStateOf(false) }
        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            Column {
                OutlinedButton(
                    onClick = { showingExtensions = true },
                    enabled = !isMutating,
                ) {
                    Text(copy.text("sharedReadingExtend", language))
                }
                DropdownMenu(
                    expanded = showingExtensions,
                    onDismissRequest = { showingExtensions = false },
                ) {
                    listOf(7, 14, 30).forEach { days ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    copy.text(
                                        "sharedReadingExtendDays",
                                        language,
                                        parameters = mapOf("days" to days.toString()),
                                    )
                                )
                            },
                            onClick = {
                                showingExtensions = false
                                onAction("extend", days)
                            },
                        )
                    }
                }
            }
            OutlinedButton(
                onClick = { onAction("finalize", null) },
                enabled = !isMutating,
            ) {
                Text(copy.text("sharedReadingFinalize", language))
            }
        }
    }
}

@Composable
private fun PendingReadingSelection(
    round: SharedReadingRound,
    readingId: String,
    books: List<ClubBook>,
    library: List<LibraryEntry>,
    allowsReadingImport: Boolean,
    deadlinePassed: Boolean,
    isMutating: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onSelect: (String, String?) -> Unit,
) {
    val records = eligibleImportRecords(round, books, library, deadlinePassed, allowsReadingImport)

    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        Text(
            copy.text("sharedReadingPending", language),
            style = BookclubThemeValues.type.labelBold,
        )

        if (deadlinePassed) {
            BookclubNotice(copy.text("sharedReadingDeadlinePassed", language), false)
        } else {
            OutlinedButton(
                onClick = { onSelect("start_new", null) },
                enabled = !isMutating && readingId.isNotBlank(),
            ) {
                Text(copy.text("sharedReadingStartNew", language))
            }
        }

        if (records.isNotEmpty()) {
            Text(
                copy.text("sharedReadingImportTitle", language),
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
            records.forEach { record ->
                OutlinedButton(
                    onClick = { onSelect("import_existing", record.id) },
                    enabled = !isMutating,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        copy.text(
                            "sharedReadingImportRecord",
                            language,
                            parameters = mapOf(
                                "status" to readingStatusLabel(record.readingStatus, copy, language),
                                "date" to formatSharedDate(record.updatedAt, language),
                            ),
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun SharedReadingHistoryRow(
    round: SharedReadingRound,
    books: List<ClubBook>,
    copy: ProductCopy,
    language: ProductLanguage,
) {
    BookclubCard {
        Text(
            books.firstOrNull { it.id == round.clubBookId }?.book?.title
                ?: copy.text("sharedReadingBookFallback", language),
        )
        Text(
            copy.text(
                "sharedReadingFinished",
                language,
                parameters = mapOf(
                    "date" to formatSharedDate(round.finalizedAt ?: round.deadlineAt, language)
                ),
            ),
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun SharedReadingScheduleDialog(
    round: SharedReadingRound,
    isMutating: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onConfirm: (String, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var startsAt by remember(round.id) {
        mutableStateOf(
            parseInstant(round.startsAt)?.atZone(ZoneId.systemDefault())
                ?.takeIf { it.isAfter(ZonedDateTime.now()) }
                ?: ZonedDateTime.now().plusHours(1)
        )
    }
    var duration by remember(round.id) { mutableStateOf(round.durationDays.coerceIn(1, 365)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(copy.text("sharedReadingEditSchedule", language)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                OutlinedButton(
                    onClick = { showDateTimePicker(context, startsAt) { startsAt = it } },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        copy.text(
                            "sharedReadingScheduledFor",
                            language,
                            parameters = mapOf(
                                "date" to formatSharedDate(startsAt.toInstant().toString(), language)
                            ),
                        )
                    )
                }
                SharedReadingDurationControl(
                    value = duration,
                    copy = copy,
                    language = language,
                    onValueChange = { duration = it },
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(startsAt.toInstant().toString(), duration) },
                enabled = !isMutating,
            ) {
                Text(copy.text("sharedReadingSaveSchedule", language))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(copy.text("cancelAction", language))
            }
        },
    )
}

@Composable
internal fun SharedReadingDurationControl(
    value: Int,
    copy: ProductCopy,
    language: ProductLanguage,
    showsPresets: Boolean = false,
    onValueChange: (Int) -> Unit,
) {
    val duration = value.coerceIn(1, 365)
    if (showsPresets) {
        SharedReadingDurationPicker(duration, copy, language, onValueChange = onValueChange)
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
        Text(
            copy.text("sharedReadingDurationLabel", language),
            style = BookclubThemeValues.type.labelBold,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val previous = (duration - 1).coerceAtLeast(1)
            OutlinedButton(
                onClick = { onValueChange(previous) },
                enabled = duration > 1,
            ) {
                Icon(
                    Icons.Outlined.Remove,
                    contentDescription = copy.text(
                        "sharedReadingDays",
                        language,
                        parameters = mapOf("days" to previous.toString()),
                    ),
                )
            }
            Text(
                copy.text(
                    "sharedReadingDays",
                    language,
                    parameters = mapOf("days" to duration.toString()),
                ),
                style = BookclubThemeValues.type.bodyMedium,
            )
            val next = (duration + 1).coerceAtMost(365)
            OutlinedButton(
                onClick = { onValueChange(next) },
                enabled = duration < 365,
            ) {
                Icon(
                    Icons.Outlined.Add,
                    contentDescription = copy.text(
                        "sharedReadingDays",
                        language,
                        parameters = mapOf("days" to next.toString()),
                    ),
                )
            }
        }
    }
}

private fun eligibleImportRecords(
    round: SharedReadingRound,
    books: List<ClubBook>,
    library: List<LibraryEntry>,
    deadlinePassed: Boolean,
    allowsReadingImport: Boolean,
): List<ReadingRecord> {
    if (!allowsReadingImport) return emptyList()
    val targetBookId = books.firstOrNull { it.id == round.clubBookId }?.book?.id ?: return emptyList()
    return library
        .filter { it.book.id == targetBookId }
        .flatMap { entry -> listOfNotNull(entry.currentRecord) + entry.history }
        .distinctBy(ReadingRecord::id)
        .filter {
            it.readingStatus in setOf(
                ReadingStatus.Reading,
                ReadingStatus.Paused,
                ReadingStatus.Completed,
            )
        }
        .filter { !deadlinePassed || it.readingStatus == ReadingStatus.Completed }
        .sortedByDescending { parseInstant(it.updatedAt) ?: Instant.MIN }
}

private fun readingStatusLabel(
    status: ReadingStatus,
    copy: ProductCopy,
    language: ProductLanguage,
): String = when (status) {
    ReadingStatus.Reading -> copy.text("bookStatusReading", language)
    ReadingStatus.Paused -> copy.text("bookStatusPaused", language)
    ReadingStatus.Completed -> copy.text("clubReadingFinished", language)
    ReadingStatus.Abandoned, ReadingStatus.Unknown -> copy.text("clubReadingUnavailable", language)
}

private fun parseInstant(value: String): Instant? = runCatching { Instant.parse(value) }.getOrNull()

internal fun canStartSharedReadingRound(round: SharedReadingRound): Boolean =
    round.state == "scheduled"

internal fun formatSharedDate(value: String, language: ProductLanguage): String = runCatching {
    DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
        .withLocale(
            if (language == ProductLanguage.PortugueseBR) Locale.forLanguageTag("pt-BR") else Locale.US
        )
        .format(Instant.parse(value).atZone(ZoneId.systemDefault()))
}.getOrDefault(value)

internal fun showDateTimePicker(
    context: Context,
    initial: ZonedDateTime,
    onSelected: (ZonedDateTime) -> Unit,
) {
    val dateDialog = DatePickerDialog(
        context,
        { _, year, month, day ->
            TimePickerDialog(
                context,
                { _, hour, minute ->
                    val selected = ZonedDateTime.of(
                        year,
                        month + 1,
                        day,
                        hour,
                        minute,
                        0,
                        0,
                        ZoneId.systemDefault(),
                    )
                    val earliest = ZonedDateTime.now().plusMinutes(1)
                    onSelected(if (selected.isAfter(earliest)) selected else earliest)
                },
                initial.hour,
                initial.minute,
                true,
            ).show()
        },
        initial.year,
        initial.monthValue - 1,
        initial.dayOfMonth,
    )
    dateDialog.datePicker.minDate = System.currentTimeMillis()
    dateDialog.show()
}

@Composable
internal fun SharedReadingLoadingState(label: String, canManage: Boolean = false) {
    val type = BookclubThemeValues.type
    BookclubCard(
        modifier = Modifier.clearAndSetSemantics { contentDescription = label },
        contentPadding = BookclubSpace.cardPadding,
        contentSpacing = BookclubSpace.stackMd,
    ) {
        BookclubSkeletonLine(type.labelBold, width = BookclubSpace.s6 * 3)
        Column {
            BookclubSkeletonLine(type.headlineLarge)
            BookclubSkeletonLine(type.headlineLarge)
        }
        BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6 * 4)
        if (canManage) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                repeat(2) {
                    Box(Modifier.weight(1f).height(BookclubSpace.controlHeightSm).background(BookclubThemeValues.colors.surfaceContainerHigh, RoundedCornerShape(BookclubRadius.pill)))
                }
            }
        }
    }
}
