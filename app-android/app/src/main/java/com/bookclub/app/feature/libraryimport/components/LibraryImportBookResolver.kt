package com.bookclub.app.feature.libraryimport.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.libraryImportResolverTitle
import com.bookclub.app.feature.libraryimport.models.LibraryImportRow
import com.bookclub.app.feature.search.models.BookSearchItem
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubField
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.PageBackdrop

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibraryImportBookResolver(
    row: LibraryImportRow,
    results: List<BookSearchItem>,
    isSearching: Boolean,
    searchFailed: Boolean,
    isResolving: Boolean,
    copy: BookclubCopy,
    onSearch: (String) -> Unit,
    onSelect: (BookSearchItem) -> Unit,
    onCancel: () -> Unit,
) {
    var query by androidx.compose.runtime.remember(row.id) {
        androidx.compose.runtime.mutableStateOf(row.isbn13 ?: row.isbn10 ?: row.title)
    }
    androidx.compose.runtime.LaunchedEffect(query) { onSearch(query) }
    val maxHeight = LocalConfiguration.current.screenHeightDp.dp * BookclubLayout.sheetMaxHeightFraction
    ModalBottomSheet(
        onDismissRequest = onCancel,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false),
        modifier = Modifier.semantics { testTagsAsResourceId = true },
    ) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

        Column(Modifier.fillMaxWidth().heightIn(max = maxHeight)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = BookclubSpace.pageHorizontalInset),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    copy.libraryImportResolverTitle,
                    modifier = Modifier.weight(1f),
                    style = BookclubThemeValues.type.labelBold,
                )
                TextButton(onClick = onCancel) { Text(copy.cancelAction) }
            }
            BookclubPage(
                flow = BookclubPageFlow.Form,
                backdrop = PageBackdrop.None,
                modifier = Modifier.weight(1f),
            ) {
                BookclubField(
                    label = copy.text("searchTitle"),
                    placeholder = copy.text("searchTitle"),
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.testTag("library-import.resolver.query"),
                )
                if (isSearching) {
                    CircularProgressIndicator(
                        modifier = Modifier.semantics {
                            contentDescription = copy.text("searchLoading")
                        },
                    )
                }
                if (searchFailed) BookclubNotice(copy.text("clubBookSearchFailed"), isError = true)
                if (results.isEmpty() && !isSearching && !searchFailed) {
                    Text(copy.text("clubBookSearchNoResults"), style = BookclubThemeValues.type.bodyMedium)
                }
                results.forEach { item ->
                    TextButton(
                        onClick = { onSelect(item) },
                        enabled = !isResolving,
                        modifier = Modifier.fillMaxWidth().testTag("library-import.resolver.result.${item.id}"),
                        contentPadding = PaddingValues(0.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = BookclubThemeValues.colors.onSurface),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s2),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BookclubCover(
                                title = item.title,
                                imageReference = item.coverURL?.toString(),
                                modifier = Modifier.clearAndSetSemantics { },
                                width = BookclubCoverMetric.smallWidth,
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                                horizontalAlignment = Alignment.Start,
                            ) {
                                Text(item.title, style = BookclubThemeValues.type.labelBold)
                                Text(item.authorLine, style = BookclubThemeValues.type.labelSmall)
                                if (item.publisher.isNotEmpty()) Text(item.publisher, style = BookclubThemeValues.type.labelSmall)
                                item.publishedYear?.let { Text(it, style = BookclubThemeValues.type.labelSmall) }
                                item.isbnLine?.let { Text(it, style = BookclubThemeValues.type.labelSmall) }
                                when (item.source) {
                                    BookSearchItem.Source.GoogleBooks -> Text(
                                        copy.text("bookSourceAttributionGoogleBooks"),
                                        style = BookclubThemeValues.type.labelSmall,
                                    )
                                    BookSearchItem.Source.OpenLibrary -> Text(
                                        copy.text("bookSourceAttributionOpenLibrary"),
                                        style = BookclubThemeValues.type.labelSmall,
                                    )
                                    else -> Unit
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
