package com.bookclub.app.feature.libraryimport.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.libraryImportCompleted
import com.bookclub.app.core.copy.libraryImportCounts
import com.bookclub.app.core.copy.libraryImportExpired
import com.bookclub.app.core.copy.libraryImportFailed
import com.bookclub.app.core.copy.libraryImportNeedsReview
import com.bookclub.app.core.copy.libraryImportProcessing
import com.bookclub.app.core.copy.libraryImportProgress
import com.bookclub.app.core.copy.libraryImportQueued
import com.bookclub.app.core.copy.libraryImportRefresh
import com.bookclub.app.core.copy.libraryImportUnknownStatus
import com.bookclub.app.core.copy.libraryImportUploading
import com.bookclub.app.core.copy.libraryImportStatusFailed
import com.bookclub.app.core.copy.libraryImportUploadFailed
import com.bookclub.app.feature.libraryimport.models.LibraryImportSnapshot
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun LibraryImportProgressCard(
    snapshot: LibraryImportSnapshot,
    isRefreshing: Boolean,
    errorMessage: String?,
    copy: BookclubCopy,
    onRefresh: () -> Unit,
) {
    val status = when (snapshot.status) {
        "queued" -> copy.libraryImportQueued
        "processing" -> copy.libraryImportProcessing
        "needs_review" -> copy.libraryImportNeedsReview
        "completed" -> copy.libraryImportCompleted
        "failed" -> if (snapshot.failureCode == "expired") copy.libraryImportExpired else copy.libraryImportFailed
        else -> copy.libraryImportUnknownStatus
    }
    BookclubCard(contentPadding = BookclubSpace.s2) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            Text(status, style = BookclubThemeValues.type.headlineSmall, modifier = Modifier.testTag("library-import.status"))
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                progress = { if (snapshot.totalRows == 0) 0f else snapshot.processedRows.toFloat() / snapshot.totalRows },
                trackColor = BookclubThemeValues.colors.surfaceContainerHigh,
                color = BookclubThemeValues.colors.primary,
            )
            Text(
                copy.libraryImportProgress(snapshot.processedRows, snapshot.totalRows),
                style = com.bookclub.app.ui.theme.BookclubThemeValues.type.bodyMedium,
            )
            Text(
                copy.libraryImportCounts(snapshot.importedRows, snapshot.skippedRows, snapshot.unmatchedRows),
                style = BookclubThemeValues.type.labelSmall,
                modifier = Modifier.testTag("library-import.counts"),
            )
            errorMessage?.let { BookclubNotice(it, isError = true) }
            BookclubButton(
                label = copy.libraryImportRefresh,
                onClick = onRefresh,
                variant = BookclubButtonVariant.Tonal,
                size = BookclubButtonSize.Medium,
                enabled = !isRefreshing,
                isLoading = isRefreshing,
                modifier = Modifier.testTag("library-import.refresh"),
            )
        }
    }
}
