package com.bookclub.app.feature.userbook.sheets

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.feature.clubs.vault.ClubVaultNoteSheet
import com.bookclub.app.feature.userbook.components.BookPageSheet
import com.bookclub.app.feature.userbook.components.PersonalBookDeleteReadingDialog
import com.bookclub.app.feature.userbook.components.PersonalBookRemoveDialog
import com.bookclub.app.feature.userbook.models.readingPeriod
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubNotice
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
                BookPageSheet(entry, state, copy, language, actions)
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
                ClubVaultNoteSheet(sheet, entry, state, copy, language, actions)
            }
        }
        is ProductSheet.DeleteReading -> {
            val entry = state.product.library.entries.firstOrNull { it.id == sheet.userBookId }
            val record = entry?.history?.firstOrNull { it.id == sheet.readingRecordId }
            val period = record?.let { readingPeriod(it, 1, copy, language) }
                ?: copy.text("bookReadingHistoryTitle", language)
            PersonalBookDeleteReadingDialog(
                period = period,
                error = entry?.let { state.product.library.operationErrors[it.id] },
                isLoading = sheet.userBookId in state.product.library.mutatingIds,
                copy = copy,
                language = language,
                onConfirm = { actions.deleteReading(sheet.userBookId, sheet.readingRecordId) },
                onCancel = actions.dismissSheet,
            )
        }
        is ProductSheet.RemoveBook -> {
            PersonalBookRemoveDialog(
                error = state.product.library.operationErrors[sheet.userBookId],
                isLoading = sheet.userBookId in state.product.library.mutatingIds,
                copy = copy,
                language = language,
                onConfirm = { actions.removeBook(sheet.userBookId) },
                onCancel = actions.dismissSheet,
            )
        }
        else -> Unit
    }
}
