package com.bookclub.app.feature.sharedreading

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubBook
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.core.product.sharedreading.SharedReadingRound
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun PendingReadingSelection(
    round: SharedReadingRound,
    readingId: String,
    books: List<ClubBook>,
    library: List<LibraryEntry>,
    allowsReadingImport: Boolean,
    deadlinePassed: Boolean,
    isMutating: Boolean,
    error: String? = null,
    copy: ProductCopy,
    language: ProductLanguage,
    onSelect: (String, String?) -> Unit,
    showPendingLabel: Boolean = true,
) {
    val records = eligibleImportRecords(round, books, library, deadlinePassed, allowsReadingImport)
    var lastSelection by remember(readingId) { mutableStateOf<Pair<String, String?>?>(null) }
    val preferredRecordId = books.firstOrNull { it.id == round.clubBookId }?.let { target ->
        library.firstOrNull {
            it.book.source == target.book.source &&
                (it.book.id == target.book.id ||
                    (!target.book.externalId.isNullOrBlank() && it.book.externalId == target.book.externalId))
        }?.currentRecord?.id
    }
    val primaryRecord = records.firstOrNull { it.id == preferredRecordId } ?: records.firstOrNull()
    val otherRecords = records.filter { it.id != primaryRecord?.id }

    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        if (showPendingLabel) {
            Text(
                copy.text("sharedReadingPending", language),
                style = BookclubThemeValues.type.labelBold,
            )
        }

        error?.let { BookclubNotice(it, true) }

        if (error != null && lastSelection != null) {
            OutlinedButton(
                onClick = {
                    lastSelection?.let { (selection, recordId) -> onSelect(selection, recordId) }
                },
                enabled = !isMutating,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(copy.text("retryAction", language))
            }
        }

        if (deadlinePassed) {
            BookclubNotice(copy.text("sharedReadingDeadlinePassed", language), false)
        }

        primaryRecord?.let { record ->
            SharedReadingChoiceCard(
                title = copy.text("sharedReadingUseExistingReading", language),
                detail = copy.text(
                    "sharedReadingUseExistingReadingDetail",
                    language,
                    parameters = mapOf(
                        "pages" to record.currentPage.toString(),
                        "total" to record.pageCount.toString(),
                    ),
                ),
                icon = Icons.AutoMirrored.Outlined.LibraryBooks,
                containerColor = BookclubThemeValues.colors.primaryFixed,
                titleColor = BookclubThemeValues.colors.onPrimaryFixedVariant,
                detailColor = BookclubThemeValues.colors.onPrimaryFixedVariant,
                enabled = !isMutating,
                isPrimary = true,
                onClick = {
                    lastSelection = "import_existing" to record.id
                    onSelect("import_existing", record.id)
                },
            )
        }

        if (!deadlinePassed) {
            SharedReadingChoiceCard(
                title = copy.text("sharedReadingStartNew", language),
                detail = copy.text("sharedReadingStartNewDetail", language),
                icon = Icons.Outlined.Add,
                containerColor = BookclubThemeValues.colors.surfaceContainerLow,
                titleColor = BookclubThemeValues.colors.primary,
                detailColor = BookclubThemeValues.colors.onSurfaceVariant,
                enabled = !isMutating && readingId.isNotBlank(),
                isPrimary = false,
                onClick = {
                    lastSelection = "start_new" to null
                    onSelect("start_new", null)
                },
            )
        }

        if (otherRecords.isNotEmpty()) {
            Text(
                copy.text("sharedReadingOtherCycles", language),
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
            otherRecords.forEach { record ->
                OutlinedButton(
                    onClick = {
                        lastSelection = "import_existing" to record.id
                        onSelect("import_existing", record.id)
                    },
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
