package com.bookclub.app.feature.libraryimport.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.libraryImportLibraryFull
import com.bookclub.app.core.copy.libraryImportNoMatch
import com.bookclub.app.core.copy.libraryImportProviderUnavailable
import com.bookclub.app.core.copy.libraryImportResolve
import com.bookclub.app.core.copy.libraryImportSkip
import com.bookclub.app.feature.libraryimport.models.LibraryImportRow
import com.bookclub.app.ui.components.BookclubActionGroup
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun LibraryImportReviewRow(
    row: LibraryImportRow,
    isWorking: Boolean,
    copy: BookclubCopy,
    onResolve: () -> Unit,
    onSkip: () -> Unit,
) {
    val reason = when (row.reason) {
        "provider_unavailable" -> copy.libraryImportProviderUnavailable
        "library_full" -> copy.libraryImportLibraryFull
        else -> copy.libraryImportNoMatch
    }
    BookclubCard(contentPadding = BookclubSpace.s2) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            Text(row.title, style = BookclubThemeValues.type.labelBold, modifier = Modifier.testTag("library-import.row.${row.id}"))
            row.author?.takeIf(String::isNotBlank)?.let {
                Text(it, style = BookclubThemeValues.type.bodyMedium)
            }
            (row.isbn13 ?: row.isbn10)?.let { Text(it, style = BookclubThemeValues.type.labelSmall) }
            Text(reason, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
            BookclubActionGroup {
                BookclubButton(
                    copy.libraryImportResolve,
                    onResolve,
                    size = BookclubButtonSize.Medium,
                    variant = BookclubButtonVariant.Tonal,
                    enabled = !isWorking,
                    modifier = Modifier.testTag("library-import.row.${row.id}.resolve"),
                )
                BookclubButton(
                    copy.libraryImportSkip,
                    onSkip,
                    size = BookclubButtonSize.Medium,
                    variant = BookclubButtonVariant.Text,
                    enabled = !isWorking,
                    modifier = Modifier.testTag("library-import.row.${row.id}.skip"),
                )
            }
        }
    }
}
