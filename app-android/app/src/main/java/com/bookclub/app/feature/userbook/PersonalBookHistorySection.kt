package com.bookclub.app.feature.userbook

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubSectionTitle
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun PersonalBookHistorySection(
    entry: LibraryEntry,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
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
