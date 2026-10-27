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
import com.bookclub.app.feature.library.store.LibraryStore
import com.bookclub.app.feature.library.store.insert
import com.bookclub.app.feature.readinggoal.store.ReadingGoalStore
import com.bookclub.app.feature.readinggoal.models.ReadingGoalSelection
import com.bookclub.app.feature.search.BookSourceAttributionList
import com.bookclub.app.feature.search.models.BookSearchItem
import com.bookclub.app.feature.search.store.SearchViewModel
import com.bookclub.app.ui.LocalBookclubTaskScope
import com.bookclub.app.ui.LocalProductCopy
import com.bookclub.app.ui.components.BookclubSearchField
import com.bookclub.app.ui.components.BookclubTextButton
import kotlinx.coroutines.launch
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
    copy: BookclubCopy, searchModel: SearchViewModel, library: LibraryStore, goal: ReadingGoalStore, year: Int,
    onSave: (List<String>) -> Unit, onCancel: () -> Unit,
) {
    var selected by remember { mutableStateOf(selectedIDs) }
    var isSearchingBooks by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onCancel,
        sheetState = sheetState,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
    ) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()
        Column(Modifier.fillMaxWidth().fillMaxHeight().padding(horizontal = BookclubSpace.pageHorizontalInset)) {
            Text(copy.text("readingGoalChooseBooks"), style = BookclubThemeValues.type.headlineSmall)
            BookclubTextButton(copy.text("readingGoalAddBook"), { isSearchingBooks = true },
                modifier = Modifier.testTag("reading-goal.add-book"))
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
    if (isSearchingBooks) {
        ReadingGoalSearchSheet(searchModel, library, goal, year, copy, selected,
            hasPendingChanges = selected != goal.viewsByYear[year]?.goalBooks.orEmpty().map { it.userBookId }.toSet(),
            onAdded = { id -> selected = selected + id },
            onDismiss = { isSearchingBooks = false; goal.clearSaveFailure() })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReadingGoalSearchSheet(
    sourceModel: SearchViewModel, library: LibraryStore, goal: ReadingGoalStore, year: Int,
    copy: BookclubCopy, selectedIDs: Set<String>, hasPendingChanges: Boolean, onAdded: (String) -> Unit, onDismiss: () -> Unit,
) {
    val model = remember(sourceModel) { sourceModel.makeSecondarySearchModel() }
    val search by model.state.collectAsState()
    val libraryState by library.state.collectAsState()
    val goalState by goal.uiState.collectAsState()
    val taskScope = LocalBookclubTaskScope.current
    val productCopy = LocalProductCopy.current
    fun ownedBook(item: BookSearchItem): LibraryBook? = libraryState.books.firstOrNull { entry ->
        (item.bookID != null && item.bookID == entry.book.id) ||
            (!item.externalId.isNullOrEmpty() && item.externalId == entry.book.externalId)
    }
    fun addToGoal(id: String) {
        val ids = ReadingGoalSelection.adding(id, selectedIDs) ?: return
        taskScope.launch { if (goal.save(ids.size, year, ids)) { onAdded(id); onDismiss() } }
    }
    LaunchedEffect(search.addedBook?.id) {
        model.consumeAddedBook()?.let { added ->
            library.insert(added)
            addToGoal(added.id)
        }
    }
    ModalBottomSheet(onDismissRequest = { if (!model.isAddingAny && !goalState.isSaving) onDismiss() }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = Modifier.semantics { testTagsAsResourceId = true }) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()
        Column(Modifier.fillMaxWidth().fillMaxHeight().padding(horizontal = BookclubSpace.pageHorizontalInset)) {
            Text(copy.text("readingGoalAddSearchTitle"), style = BookclubThemeValues.type.headlineSmall)
            BookclubSearchField(copy.text("searchPlaceholder"), search.term,
                { model.termChanged(it, copy.language) }, copy.text("searchClear"), { model.submit(copy.language) },
                Modifier.testTag("reading-goal.search"))
            if (hasPendingChanges) Text(copy.text("readingGoalAddSavesDraft"), style = BookclubThemeValues.type.bodyMedium)
            if (selectedIDs.size >= 500) Text(copy.text("readingGoalSelectionLimit"), style = BookclubThemeValues.type.bodyMedium)
            (search.errorMessage ?: search.addErrorMessage)?.let { BookclubNotice(it, true) }
            if (goalState.saveFailed) BookclubNotice(copy.text(if (goalState.saveAtLimit) "readingGoalSelectionLimit" else "readingGoalAddSearchFailed"), true)
            if (search.isSearching) Text(copy.text("searchLoading"))
            LazyColumn(Modifier.weight(1f)) {
                items(search.results, key = { it.id }) { item ->
                    val owned = ownedBook(item)
                    if (item.isAddable || owned != null) {
                        Row(Modifier.fillMaxWidth().padding(vertical = BookclubSpace.stackSm),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s2)) {
                            BookclubCover(item.title, item.coverURL?.toString(), width = BookclubCoverMetric.smallWidth)
                            Column(Modifier.weight(1f)) {
                                Text(item.title, style = BookclubThemeValues.type.headlineSmall, color = BookclubThemeValues.colors.onSurface)
                                Text(item.authorLine, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
                            }
                            BookclubTextButton(copy.text("readingGoalAddAction"), onClick = {
                                goal.clearSaveFailure()
                                if (owned != null) addToGoal(owned.id) else model.add(item, copy.language)
                            }, enabled = !model.isAddingAny && !goalState.isSaving && (selectedIDs.size < 500 || owned?.id in selectedIDs),
                                modifier = Modifier.testTag("reading-goal.search.add.${item.id}"))
                        }
                    }
                }
                if (model.canLoadMore) item {
                    BookclubTextButton(copy.text("searchLoadMore"), { model.loadMore(copy.language) })
                }
                if (search.results.isNotEmpty()) item { BookSourceAttributionList(search.results, productCopy, copy.language) }
            }
            BookclubButton(copy.cancelAction, onDismiss, enabled = !model.isAddingAny && !goalState.isSaving, variant = BookclubButtonVariant.Text)
        }
    }
}
