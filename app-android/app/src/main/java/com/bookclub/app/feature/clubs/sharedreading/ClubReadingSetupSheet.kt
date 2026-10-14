package com.bookclub.app.feature.clubs.sharedreading

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.ReadingRecord
import com.bookclub.app.core.product.ReadingStatus
import com.bookclub.app.feature.clubs.overview.CancelSheet
import com.bookclub.app.feature.clubs.overview.ClubMutationNotice
import com.bookclub.app.feature.clubs.overview.ClubSheetColumn
import com.bookclub.app.ui.BookclubActions
import com.bookclub.app.ui.clubCapabilities
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubIconButton
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.displayName
import com.bookclub.app.feature.sharedreading.formatSharedDate
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import java.time.Instant

@Composable
internal fun ClubReadingSetupSheet(
    sheet: ProductSheet.ClubReadingSetup,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[sheet.clubId]
    val book = snapshot?.books?.firstOrNull { it.id == sheet.clubBookId }
    val local = book?.let { target -> state.product.library.entries.firstOrNull {
        it.book.source == target.book.source &&
            (it.book.id == target.book.id ||
                (!target.book.externalId.isNullOrBlank() && target.book.externalId == it.book.externalId))
    } }
    val importRecords = if (snapshot?.club?.allowsReadingImport == true) {
        local?.let { entry ->
            (listOfNotNull(entry.currentRecord) + entry.history)
                .distinctBy(ReadingRecord::id)
                .filter {
                    it.readingStatus in setOf(
                        ReadingStatus.Reading,
                        ReadingStatus.Paused,
                        ReadingStatus.Completed,
                    )
                }
                .sortedByDescending { runCatching { Instant.parse(it.updatedAt) }.getOrDefault(Instant.MIN) }
        }.orEmpty()
    } else emptyList()
    val canStart = snapshot?.let(::clubCapabilities)?.canStartReading == true
    ClubSheetColumn {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                copy.text("clubReadingSetupTitle", language),
                modifier = Modifier.weight(1f),
                style = BookclubThemeValues.type.headlineMedium,
            )
            BookclubIconButton(
                icon = Icons.Outlined.Close,
                contentDescription = copy.text("cancelAction", language),
                onClick = actions.dismissSheet,
                enabled = !state.product.clubs.isMutating,
            )
        }
        if (!canStart) BookclubNotice(copy.text("clubClosedNotice", language), false)
        if (book != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.Top) {
                BookclubCover(book.book.title, book.book.normalizedCoverUrl, width = BookclubCoverMetric.largeWidth)
                Column(Modifier.weight(1f)) {
                    Text(book.book.title, style = BookclubThemeValues.type.headlineMedium)
                    Text(
                        book.book.authorLine,
                        style = BookclubThemeValues.type.bodyMedium,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                }
            }
        }
        Text(
            copy.text(
                if (importRecords.isEmpty()) "clubReadingSetupFreshSubtitle"
                else "clubReadingSetupImportSubtitle",
                language,
            ),
            style = BookclubThemeValues.type.bodyLarge,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        ClubMutationNotice(state, copy)
        if (canStart && book != null) {
            BookclubButton(
                copy.text("clubStartFresh", language),
                onClick = {
                    actions.createClubReading(
                        sheet.clubId,
                        sheet.clubBookId,
                        "start_new",
                        null,
                    )
                },
                isLoading = state.product.clubs.isMutating,
            )

            if (importRecords.isNotEmpty()) {
                Text(
                    copy.text("sharedReadingImportTitle", language),
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
                importRecords.forEach { record ->
                    BookclubButton(
                        copy.text(
                            "sharedReadingImportRecord",
                            language,
                            parameters = mapOf(
                                "status" to clubImportStatusLabel(record.readingStatus, copy, language),
                                "date" to formatSharedDate(record.updatedAt, language),
                            ),
                        ),
                        onClick = {
                            actions.createClubReading(
                                sheet.clubId,
                                sheet.clubBookId,
                                "import_existing",
                                record.id,
                            )
                        },
                        variant = BookclubButtonVariant.Ghost,
                        size = BookclubButtonSize.Medium,
                        isLoading = state.product.clubs.isMutating,
                    )
                }
            }
        }
    }
}

private fun clubImportStatusLabel(
    status: ReadingStatus,
    copy: ProductCopy,
    language: ProductLanguage,
): String = when (status) {
    ReadingStatus.Reading -> copy.text("bookStatusReading", language)
    ReadingStatus.Paused -> copy.text("bookStatusPaused", language)
    ReadingStatus.Completed -> copy.text("clubReadingFinished", language)
    ReadingStatus.Abandoned,
    ReadingStatus.Unknown -> copy.text("clubReadingUnavailable", language)
}

@Composable
internal fun ClubReadingWithdrawalSheet(
    sheet: ProductSheet.ClubReadingWithdrawal,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[sheet.clubId] ?: return
    val reading = snapshot.readings.firstOrNull { it.id == sheet.readingId } ?: return
    val book = snapshot.books.firstOrNull { it.id == reading.clubBookId } ?: return
    ClubSheetColumn {
        Text(
            copy.text(
                "clubRemoveReadingTitle",
                language,
                parameters = mapOf("bookTitle" to book.book.title, "clubName" to snapshot.club.displayName(copy, language)),
            ),
            style = BookclubThemeValues.type.headlineMedium,
        )
        Text(
            copy.text(
                "clubRemoveReadingBody",
                language,
                parameters = mapOf("bookTitle" to book.book.title, "clubName" to snapshot.club.displayName(copy, language)),
            ),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            (1..2).forEach { variant ->
                Text(
                    copy.text(
                        "clubRemoveReadingFacts",
                        language,
                        variant = variant,
                        parameters = mapOf("bookTitle" to book.book.title, "clubName" to snapshot.club.displayName(copy, language)),
                    ),
                    style = BookclubThemeValues.type.bodyMedium,
                )
            }
        }
        ClubMutationNotice(state, copy)
        BookclubButton(
            copy.text("clubRemoveReadingConfirm", language),
            onClick = { actions.withdrawClubReading(sheet.clubId, sheet.readingId) },
            variant = BookclubButtonVariant.Danger,
            isLoading = state.product.clubs.isMutating,
        )
        CancelSheet(language, copy, actions, enabled = !state.product.clubs.isMutating)
    }
}
