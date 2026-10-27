package com.bookclub.app.feature.readinggoal.components

import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** Selects owned books for one goal without changing their reading status. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReadingGoalBooksSheet(
    books: List<LibraryBook>, selectedIDs: Set<String>, isLoading: Boolean, loadFailed: Boolean, onRetry: () -> Unit,
    isSaving: Boolean, saveFailed: Boolean,
    copy: BookclubCopy, onSave: (List<String>) -> Unit, onCancel: () -> Unit,
) {
    var selected by remember { mutableStateOf(selectedIDs) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onCancel,
        sheetState = sheetState,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
    ) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()
        Column(Modifier.fillMaxWidth().fillMaxHeight().padding(horizontal = BookclubSpace.pageHorizontalInset)) {
            Text(copy.text("readingGoalChooseBooks"), style = BookclubThemeValues.type.headlineSmall)
            if (selected.size >= 500) Text(copy.text("readingGoalSelectionLimit"), style = BookclubThemeValues.type.bodyMedium)
            LazyColumn(Modifier.weight(1f)) {
                if (books.isEmpty()) item {
                    when {
                        isLoading -> Text(copy.text("libraryLoading"))
                        loadFailed -> {
                            Text(copy.text("libraryLoadFailed"))
                            BookclubButton(label = copy.text("libraryRetry"), onClick = onRetry, variant = BookclubButtonVariant.Text)
                        }
                        else -> Text(copy.text("readingGoalNoLibraryBooks"))
                    }
                }
                items(books.sortedBy { it.title.lowercase() }, key = { it.id }) { book ->
                    Row(Modifier.fillMaxWidth().testTag("reading-goal.book.${book.id}").toggleable(
                        value = book.id in selected, enabled = book.id in selected || selected.size < 500,
                        role = Role.Checkbox, onValueChange = { checked ->
                            selected = if (checked) selected + book.id else selected - book.id
                        }
                    ).padding(vertical = BookclubSpace.stackSm), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s2)) {
                        BookclubCover(book.title, book.coverURL, width = BookclubCoverMetric.smallWidth)
                        Text(book.title, Modifier.weight(1f), style = BookclubThemeValues.type.labelBold)
                        Checkbox(checked = book.id in selected, onCheckedChange = null)
                    }
                }
            }
            if (saveFailed) BookclubNotice(copy.text("readingGoalSaveFailed"), true)
            BookclubButton(label = copy.text("readingGoalSaveAction"), onClick = { onSave(selected.sorted()) },
                enabled = !isSaving && selected.size <= 500, modifier = Modifier.testTag("reading-goal.books.save"))
            BookclubButton(label = copy.text("cancelAction"), onClick = onCancel, variant = BookclubButtonVariant.Text)
        }
    }
}
