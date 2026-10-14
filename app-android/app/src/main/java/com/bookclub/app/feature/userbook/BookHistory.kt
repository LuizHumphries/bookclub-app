package com.bookclub.app.feature.userbook

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.core.product.userbook.ReadingRecord
import com.bookclub.app.core.product.userbook.ReadingStatus
import com.bookclub.app.core.product.locale
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubCompletionStats
import com.bookclub.app.ui.components.BookclubIconButton
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@Composable
internal fun FinishedPanel(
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
internal fun ReadingHistoryRow(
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

internal fun statusLabel(entry: LibraryEntry, copy: ProductCopy, language: ProductLanguage): String = copy.text(
    when (entry.status) {
        ReadingStatus.Reading -> "bookStatusReading"
        ReadingStatus.Paused -> "bookStatusPaused"
        ReadingStatus.Completed -> "bookStatusFinished"
        ReadingStatus.Abandoned -> "bookStatusAbandoned"
        null, ReadingStatus.Unknown -> "bookStatusWantToRead"
    },
    language,
)

internal fun bookCategory(entry: LibraryEntry, copy: ProductCopy, language: ProductLanguage): String? {
    val category = entry.book.mainCategory ?: entry.book.categories.firstOrNull() ?: return null
    val subject = category.substringAfterLast('/').trim().ifBlank { null } ?: return null
    return copy.libraryCategoryLabel(subject, language)
}

internal fun connectedClub(entry: LibraryEntry, state: BookclubUiState): Club? {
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

internal fun readingPeriod(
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

internal fun pageLineForBook(copy: ProductCopy, language: ProductLanguage, page: Int, total: Int): String = copy.text(
    "homePageOf",
    language,
    parameters = mapOf("page" to page.toString(), "total" to total.toString()),
)
