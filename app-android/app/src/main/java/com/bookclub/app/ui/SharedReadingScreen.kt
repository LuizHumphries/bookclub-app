package com.bookclub.app.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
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
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.ClubBook
import com.bookclub.app.core.product.LibraryEntry
import com.bookclub.app.core.product.ReadingRecord
import com.bookclub.app.core.product.ReadingStatus
import com.bookclub.app.core.product.SharedReadingRound
import com.bookclub.app.ui.components.BookclubBackHeader
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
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
    val isMutating = clubs.isMutating

    var showingSetup by remember(clubId) { mutableStateOf(false) }
    var editingRound by remember(clubId) { mutableStateOf<SharedReadingRound?>(null) }

    LaunchedEffect(clubId) {
        actions.loadClub(clubId, false)
        actions.loadSharedReadingRounds(clubId)
    }

    BookclubPage(
        isRefreshing = isLoading,
        onRefresh = { actions.loadSharedReadingRounds(clubId) },
        topPadding = BookclubSpace.zero,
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

            if (isLoading && rounds.isEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                    CircularProgressIndicator()
                    Text(copy.text("sharedReadingLoading", language))
                }
            }

            clubs.sharedReadingErrors[clubId]?.let { error ->
                BookclubNotice(error, true)
            }

            if (currentRound != null) {
                SharedRoundCard(
                    round = currentRound,
                    books = snapshot?.books.orEmpty(),
                    library = state.product.library.entries,
                    viewerMembershipId = snapshot?.club?.viewerMembership?.id,
                    canManage = canManage,
                    isMutating = isMutating,
                    copy = copy,
                    language = language,
                    actions = actions,
                    clubId = clubId,
                    onEdit = { editingRound = it },
                )
            } else if (!isLoading && clubs.sharedReadingErrors[clubId] == null) {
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
                Text(
                    copy.text("sharedReadingHistory", language),
                    style = BookclubThemeValues.type.headlineSmall,
                )
                finalizedRounds.forEach { round ->
                    SharedReadingHistoryRow(
                        round = round,
                        books = snapshot?.books.orEmpty(),
                        canReopen = canManage && currentRound == null,
                        isMutating = isMutating,
                        copy = copy,
                        language = language,
                        onReopen = {
                            actions.sharedReadingRoundAction(clubId, round.id, "reopen", null)
                        },
                    )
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
            onConfirm = { book, startsAt, duration ->
                actions.createSharedReadingRound(clubId, book.id, startsAt, duration)
                showingSetup = false
            },
            onDismiss = { showingSetup = false },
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
}

@Composable
private fun SharedRoundCard(
    round: SharedReadingRound,
    books: List<ClubBook>,
    library: List<LibraryEntry>,
    viewerMembershipId: String?,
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
                OutlinedButton(
                    onClick = { onAction("start", null) },
                    enabled = !isMutating,
                ) {
                    Text(copy.text("sharedReadingStartNow", language))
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
    deadlinePassed: Boolean,
    isMutating: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onSelect: (String, String?) -> Unit,
) {
    val records = eligibleImportRecords(round, books, library, deadlinePassed)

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
    canReopen: Boolean,
    isMutating: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onReopen: () -> Unit,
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
        if (canReopen) {
            OutlinedButton(onClick = onReopen, enabled = !isMutating) {
                Text(copy.text("sharedReadingReopen", language))
            }
        }
    }
}

@Composable
private fun SharedReadingSetupDialog(
    books: List<ClubBook>,
    defaultDuration: Int,
    isMutating: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onConfirm: (ClubBook, String?, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var selectedBookId by remember(books) { mutableStateOf<String?>(null) }
    var randomPreview by remember(books) { mutableStateOf(false) }
    var startsNow by remember { mutableStateOf(true) }
    var scheduledStart by remember { mutableStateOf(ZonedDateTime.now().plusHours(1)) }
    var duration by remember(defaultDuration) {
        mutableStateOf(defaultDuration.coerceIn(1, 365))
    }
    val selectedBook = books.firstOrNull { it.id == selectedBookId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(copy.text("sharedReadingChoose", language)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
            ) {
                Text(
                    copy.text("sharedReadingBookSection", language),
                    style = BookclubThemeValues.type.labelBold,
                )
                if (books.isEmpty()) {
                    BookclubNotice(copy.text("sharedReadingNoEligibleBooks", language), false)
                } else {
                    books.forEach { book ->
                        OutlinedButton(
                            onClick = {
                                selectedBookId = book.id
                                randomPreview = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                if (selectedBookId == book.id && !randomPreview) {
                                    copy.text(
                                        "sharedReadingSelectedBook",
                                        language,
                                        parameters = mapOf("title" to book.book.title),
                                    )
                                } else {
                                    book.book.title
                                }
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            val alternatives = books.filter { it.id != selectedBookId }
                            selectedBookId = (alternatives.ifEmpty { books }).random().id
                            randomPreview = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            copy.text(
                                if (randomPreview) "sharedReadingReroll" else "sharedReadingSurprise",
                                language,
                            )
                        )
                    }
                    if (randomPreview && selectedBook != null) {
                        Text(
                            copy.text(
                                "sharedReadingSelectedBook",
                                language,
                                parameters = mapOf("title" to selectedBook.book.title),
                            ),
                            color = BookclubThemeValues.colors.primary,
                        )
                    }
                }

                Spacer(Modifier.height(BookclubSpace.stackSm))
                Text(
                    copy.text("sharedReadingTimingSection", language),
                    style = BookclubThemeValues.type.labelBold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                    if (startsNow) {
                        Button(onClick = { startsNow = true }) {
                            Text(copy.text("sharedReadingStartNow", language))
                        }
                    } else {
                        OutlinedButton(onClick = { startsNow = true }) {
                            Text(copy.text("sharedReadingStartNow", language))
                        }
                    }
                    if (startsNow) {
                        OutlinedButton(onClick = { startsNow = false }) {
                            Text(copy.text("sharedReadingSchedule", language))
                        }
                    } else {
                        Button(onClick = { startsNow = false }) {
                            Text(copy.text("sharedReadingSchedule", language))
                        }
                    }
                }
                if (!startsNow) {
                    OutlinedButton(
                        onClick = {
                            showDateTimePicker(context, scheduledStart) { scheduledStart = it }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            copy.text(
                                "sharedReadingScheduledFor",
                                language,
                                parameters = mapOf(
                                    "date" to formatSharedDate(
                                        scheduledStart.toInstant().toString(),
                                        language,
                                    )
                                ),
                            )
                        )
                    }
                }

                SharedReadingDurationControl(
                    value = duration,
                    copy = copy,
                    language = language,
                    showsPresets = true,
                    onValueChange = { duration = it },
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    selectedBook?.let {
                        onConfirm(
                            it,
                            if (startsNow) null else scheduledStart.toInstant().toString(),
                            duration,
                        )
                    }
                },
                enabled = selectedBook != null && !isMutating,
            ) {
                Text(copy.text("sharedReadingStart", language))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(copy.text("closeAction", language))
            }
        },
    )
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

    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        Text(
            copy.text("sharedReadingRoundDuration", language),
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        if (showsPresets) {
            Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                listOf(14, 30, 60).forEach { days ->
                    OutlinedButton(onClick = { onValueChange(days) }) {
                        Text(
                            copy.text(
                                "sharedReadingDays",
                                language,
                                parameters = mapOf("days" to days.toString()),
                            )
                        )
                    }
                }
            }
        }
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
                style = BookclubThemeValues.type.labelBold,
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
): List<ReadingRecord> {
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

private fun formatSharedDate(value: String, language: ProductLanguage): String = runCatching {
    DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM)
        .withLocale(
            if (language == ProductLanguage.PortugueseBR) Locale.forLanguageTag("pt-BR") else Locale.US
        )
        .format(Instant.parse(value).atZone(ZoneId.systemDefault()))
}.getOrDefault(value)

private fun showDateTimePicker(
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
