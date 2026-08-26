package com.bookclub.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.Club
import com.bookclub.app.core.product.LibraryEntry
import com.bookclub.app.core.product.ReadingRecord
import com.bookclub.app.core.product.ReadingStatus
import com.bookclub.app.core.product.ReadingTransition
import com.bookclub.app.ui.components.BookclubBackHeader
import com.bookclub.app.ui.components.BookclubBadge
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.components.BookclubProgressDial
import com.bookclub.app.ui.components.BookclubRating
import com.bookclub.app.ui.components.BookclubSectionTitle
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.roundToInt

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
        BookclubPage {
            BookclubBackHeader(copy.text("backAction", language), actions.closeDetail)
            BookclubNotice(copy.text("bookLoadFailed", language), true)
        }
        return
    }
    val isWorking = userBookId in state.product.library.mutatingIds
    var menuOpen by remember(userBookId) { mutableStateOf(false) }
    var correctConfirmation by remember(userBookId) { mutableStateOf(false) }
    var draftNote by remember(userBookId) { mutableStateOf("") }
    val connectedClub = connectedClub(entry, state)

    BookclubPage {
        connectedClub?.let { club ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = BookclubThemeValues.colors.primaryFixed,
                contentColor = BookclubThemeValues.colors.onPrimaryFixedVariant,
                shape = RoundedCornerShape(BookclubRadius.small),
            ) {
                Text(
                    copy.text(
                        "bookReadingWithClub",
                        language,
                        parameters = mapOf("clubName" to club.name),
                    ),
                    modifier = Modifier.padding(horizontal = BookclubSpace.cardPadding, vertical = BookclubSpace.s1),
                    style = BookclubThemeValues.type.labelBold,
                )
            }
        }

        BookclubBackHeader(
            label = copy.text("backAction", language),
            onBack = actions.closeDetail,
            trailing = {
                Box {
                    IconButton(onClick = { menuOpen = true }, enabled = !isWorking) {
                        if (isWorking) {
                            CircularProgressIndicator(Modifier.size(22.dp), color = BookclubThemeValues.colors.primary)
                        } else {
                            Icon(Icons.Outlined.MoreHoriz, contentDescription = copy.text("bookMoreActions", language))
                        }
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        bookMenuActions(entry).forEach { action ->
                            DropdownMenuItem(
                                text = { Text(bookMenuLabel(action, copy, language)) },
                                leadingIcon = { Icon(bookMenuIcon(action), contentDescription = null) },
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
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text(copy.text("bookRemove", language), color = BookclubThemeValues.colors.error) },
                            leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = BookclubThemeValues.colors.error) },
                            onClick = {
                                menuOpen = false
                                actions.showSheet(ProductSheet.RemoveBook(entry.id))
                            },
                        )
                    }
                }
            },
        )

        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd), verticalAlignment = Alignment.Top) {
            BookclubCover(entry.book.title, entry.book.normalizedCoverUrl, width = 112.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                    BookclubBadge(
                        statusLabel(entry, copy, language),
                        progress = entry.status == ReadingStatus.Reading || entry.status == ReadingStatus.Completed,
                    )
                    bookCategory(entry)?.let { category -> BookclubBadge(category) }
                }
            }
        }

        if (entry.isFinished) {
            FinishedPanel(entry, copy, language, isWorking, actions) { correctConfirmation = true }
        } else {
            BookclubCard(
                modifier = Modifier.background(Color.Transparent),
                onClick = { actions.showSheet(ProductSheet.Page(entry.id)) },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
                    BookclubProgressDial(
                        fraction = entry.fraction,
                        text = if (entry.currentRecord == null) "0%" else "${(entry.fraction * 100).roundToInt()}%",
                    )
                    Column(Modifier.weight(1f)) {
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
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = BookclubThemeValues.colors.tertiary)
                }
            }
        }

        if (entry.previousReadings.isNotEmpty()) {
            BookclubSectionTitle(copy.text("bookReadingHistoryTitle", language))
            BookclubCard {
                entry.previousReadings.forEachIndexed { index, record ->
                    ReadingHistoryRow(entry, record, index, copy, language) {
                        actions.showSheet(ProductSheet.DeleteReading(entry.id, record.id))
                    }
                    if (index != entry.previousReadings.lastIndex) HorizontalDivider(color = BookclubThemeValues.colors.outlineVariant)
                }
            }
        }

        BookclubSectionTitle(copy.text("bookRatingTitle", language))
        BookclubRating(
            value = entry.userBook.rating,
            accessibilityValue = copy.text("bookRatingTitle", language),
            onChange = if (isWorking) null else { rating -> actions.setBookRating(entry.id, rating) },
        )

        BookclubSectionTitle(copy.text("bookNotesTitle", language))
        BookclubCard {
            if (entry.userBook.notes.isEmpty()) {
                Text(
                    copy.text("bookNotesEmpty", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            } else {
                entry.userBook.notes.forEachIndexed { index, note ->
                    Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm), verticalAlignment = Alignment.Top) {
                        Text(note, modifier = Modifier.weight(1f), style = BookclubThemeValues.type.bodyMedium)
                        IconButton(
                            onClick = {
                                actions.setBookNotes(
                                    entry.id,
                                    entry.userBook.notes.filterIndexed { noteIndex, _ -> noteIndex != index },
                                )
                            },
                            enabled = !isWorking,
                        ) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = copy.text("bookDeleteNote", language),
                                modifier = Modifier.size(BookclubIconSize.small),
                            )
                        }
                    }
                    if (index != entry.userBook.notes.lastIndex) HorizontalDivider(color = BookclubThemeValues.colors.outlineVariant)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                OutlinedTextField(
                    value = draftNote,
                    onValueChange = { draftNote = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text(copy.text("bookNotePlaceholder", language)) },
                    minLines = 1,
                    maxLines = 4,
                    enabled = !isWorking,
                    shape = RoundedCornerShape(BookclubRadius.input),
                )
                val note = draftNote.trim()
                IconButton(
                    onClick = {
                        if (note.isNotEmpty()) {
                            draftNote = ""
                            actions.setBookNotes(entry.id, entry.userBook.notes + note)
                        }
                    },
                    enabled = note.isNotEmpty() && !isWorking,
                    modifier = Modifier.background(
                        if (note.isNotEmpty()) BookclubThemeValues.colors.primary
                        else BookclubThemeValues.colors.surfaceContainerHigh,
                        CircleShape,
                    ),
                ) {
                    Icon(
                        Icons.Outlined.Add,
                        contentDescription = copy.text("bookAddNote", language),
                        tint = if (note.isNotEmpty()) BookclubThemeValues.colors.onPrimary
                        else BookclubThemeValues.colors.onSurfaceVariant,
                    )
                }
            }
        }

        state.product.library.operationErrors[entry.id]?.let { BookclubNotice(it, true) }
    }

    if (correctConfirmation) {
        AlertDialog(
            onDismissRequest = { correctConfirmation = false },
            title = { Text(copy.text("bookDidNotFinish", language)) },
            text = { Text(copy.text("bookDidNotFinishBody", language)) },
            confirmButton = {
                TextButton(onClick = {
                    correctConfirmation = false
                    actions.correctCompletion(entry.id)
                }) {
                    Text(copy.text("bookDidNotFinishConfirm", language), color = BookclubThemeValues.colors.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { correctConfirmation = false }) { Text(copy.text("bookCancel", language)) }
            },
        )
    }
}

@Composable
private fun FinishedPanel(
    entry: LibraryEntry,
    copy: ProductCopy,
    language: ProductLanguage,
    isWorking: Boolean,
    actions: BookclubActions,
    onCorrect: () -> Unit,
) {
    BookclubCard {
        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.Top) {
            Icon(
                Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = BookclubThemeValues.colors.tertiary,
                modifier = Modifier.size(30.dp),
            )
            Column(Modifier.weight(1f)) {
                Text(copy.text("bookFinishedTitle", language), style = BookclubThemeValues.type.headlineSmall)
                Text(
                    finishedDuration(entry.currentRecord, copy, language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
        }
        Text(
            copy.text("bookFinishedEditable", language),
            style = BookclubThemeValues.type.labelSmall,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        BookclubButton(
            copy.text("bookReadAgain", language),
            onClick = { actions.startOrResumeReading(entry.id) },
            variant = BookclubButtonVariant.Ghost,
            enabled = !isWorking,
        )
        BookclubButton(
            copy.text("bookDidNotFinish", language),
            onClick = onCorrect,
            variant = BookclubButtonVariant.Text,
            enabled = !isWorking,
        )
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
) {
    val period = readingPeriod(record, index + 1, copy, language)
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            Text(period, style = BookclubThemeValues.type.labelBold)
            Text(
                historyDetail(record, entry.pageCount, copy, language),
                style = BookclubThemeValues.type.labelSmall,
                color = BookclubThemeValues.colors.onSurfaceVariant,
                maxLines = 2,
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                Icons.Outlined.Close,
                contentDescription = copy.text(
                    "bookDeleteReadingAction",
                    language,
                    parameters = mapOf("period" to period),
                ),
                tint = BookclubThemeValues.colors.error,
            )
        }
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
                    isLoading = sheet.userBookId in state.product.library.mutatingIds,
                )
                BookclubButton(copy.text("bookCancel", language), actions.dismissSheet, variant = BookclubButtonVariant.Text)
            }
        }
        else -> Unit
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
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            Text(current.toString(), style = BookclubThemeValues.type.displayLarge)
            Text("/ ${entry.pageCount}", style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
        }
        Slider(value = page, onValueChange = { page = it }, valueRange = 0f..maximum.toFloat(), enabled = !isSaving)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            listOf(5, 10, 25).forEach { jump ->
                TextButton(onClick = { page = (page + jump).coerceAtMost(maximum.toFloat()) }, enabled = !isSaving) {
                    Text("+$jump")
                }
            }
            Spacer(Modifier.weight(1f))
            TextButton(
                onClick = { actions.updateBookPage(entry.id, entry.pageCount, true) },
                enabled = !entry.isFinished && !isSaving,
            ) { Text(copy.text("bookFinishAction", language)) }
        }
        state.product.library.operationErrors[entry.id]?.let { BookclubNotice(it, true) }
        BookclubButton(
            copy.text("bookSavePage", language),
            onClick = { actions.updateBookPage(entry.id, current, !entry.isFinished && current >= entry.pageCount) },
            isLoading = isSaving,
        )
        BookclubButton(copy.text("bookCancel", language), actions.dismissSheet, variant = BookclubButtonVariant.Text)
    }
}

@Composable
private fun SheetColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(BookclubSpace.containerMargin),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
    ) {
        content()
        Spacer(Modifier.height(BookclubSpace.s2))
    }
}

private sealed interface BookMenuAction {
    data class Move(val transition: ReadingTransition) : BookMenuAction
    data object ReadAgain : BookMenuAction
    data object DidNotFinish : BookMenuAction
    data object StartAgain : BookMenuAction
}

private fun bookMenuActions(entry: LibraryEntry): List<BookMenuAction> = when (entry.status) {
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
    null, ReadingStatus.Unknown -> emptyList()
}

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

private fun bookCategory(entry: LibraryEntry): String? {
    val category = entry.book.mainCategory ?: entry.book.categories.firstOrNull() ?: return null
    return category.substringAfterLast('/').trim().ifBlank { null }
}

private fun connectedClub(entry: LibraryEntry, state: BookclubUiState): Club? {
    var originFallback: Club? = null
    for (club in state.product.library.clubs) {
        val snapshot = state.product.clubs.snapshots[club.id] ?: continue
        val clubBook = snapshot.books.firstOrNull {
            it.book.id == entry.book.id ||
                (!it.book.externalId.isNullOrBlank() && it.book.externalId == entry.book.externalId)
        } ?: continue
        val viewerId = club.viewerMembership?.id
        if (viewerId != null && snapshot.readings.any {
                it.clubMembershipId == viewerId && it.clubBookId == clubBook.id && it.outcome != "withdrawn"
            }
        ) return club
        if (entry.userBook.origin == "club" && originFallback == null) originFallback = club
    }
    return originFallback
}

private fun readingPeriod(
    record: ReadingRecord,
    fallbackIndex: Int,
    copy: ProductCopy,
    language: ProductLanguage,
): String {
    val instant = listOf(record.startedAt, record.completedAt, record.abandonedAt, record.updatedAt)
        .firstNotNullOfOrNull { value -> value?.let { runCatching { Instant.parse(it) }.getOrNull() } }
    if (instant == null) {
        return copy.text("bookPreviousReading", language, parameters = mapOf("number" to fallbackIndex.toString()))
    }
    val locale = if (language == ProductLanguage.PortugueseBR) Locale.forLanguageTag("pt-BR") else Locale.US
    return DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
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
    return "$status · $pages"
}

private fun finishedDuration(record: ReadingRecord?, copy: ProductCopy, language: ProductLanguage): String {
    if (record == null) return copy.text("bookFinishedNoDuration", language)
    val start = record.startedAt?.let { runCatching { Instant.parse(it) }.getOrNull() }
    val end = record.completedAt?.let { runCatching { Instant.parse(it) }.getOrNull() }
    if (start == null || end == null) return copy.text("bookFinishedNoDuration", language)
    val minutes = Duration.between(start, end).toMinutes().coerceAtLeast(1)
    val duration = when {
        minutes < 60 -> copy.text("bookDurationMinutes", language, parameters = mapOf("count" to minutes.toString()))
        minutes < 1440 -> copy.text("bookDurationHours", language, parameters = mapOf("count" to (minutes / 60).coerceAtLeast(1).toString()))
        else -> copy.text("bookDurationDays", language, parameters = mapOf("count" to (minutes / 1440).coerceAtLeast(1).toString()))
    }
    return copy.text("bookFinishedIn", language, parameters = mapOf("duration" to duration))
}

private fun pageLineForBook(copy: ProductCopy, language: ProductLanguage, page: Int, total: Int): String = copy.text(
    "homePageOf",
    language,
    parameters = mapOf("page" to page.toString(), "total" to total.toString()),
)
