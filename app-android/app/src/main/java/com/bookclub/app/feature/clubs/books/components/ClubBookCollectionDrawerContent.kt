package com.bookclub.app.feature.clubs.books.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.books.*
import com.bookclub.app.feature.clubs.books.models.*
import com.bookclub.app.feature.library.store.LibraryStore
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

@Composable
internal fun ClubBookCollectionDrawerContent(club: APIClub, books: List<APIClubBook>, readings: List<APIClubReading>, store: LibraryStore, copy: BookclubCopy,
    canStartReading: Boolean, onOpenBook: (String) -> Unit, onStartReading: (APIClubBook) -> Unit, onResumeReading: (APIClubReading) -> Unit) {
    val library by store.state.collectAsState()
    var selectedTab by remember { mutableStateOf(ClubBookCollectionTab.ToRead) }
    val viewMode = remember { mutableStateOf(BookclubViewMode.List) }
    val ordered = books.sortedBy(::bookRank); val current = ordered.filter { it.state != "past_read" }; val past = ordered.filter { it.state == "past_read" }
    val hasBoth = current.isNotEmpty() && past.isNotEmpty()
    val visibleTab = if (hasBoth) selectedTab else if (current.isEmpty()) ClubBookCollectionTab.PastRead else ClubBookCollectionTab.ToRead
    val visible = if (visibleTab == ClubBookCollectionTab.PastRead) past else current
    val counts = latestOpenClubReadingsByMembership(readings).values.groupingBy { it.clubBookId }.eachCount()
    val leader = leadingBookID(counts); val statuses = viewerStatuses(books, library.books)
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
        if (books.isEmpty()) BookclubEmptyState(copy.text("clubNoBooksTitle"), copy.text("clubNoBooks"), Icons.Outlined.AutoStories, accent = BookclubThemeValues.accents.cobalt)
        else {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                if (hasBoth) ClubBookCollectionTabs(selectedTab, copy, onSelect = { selectedTab = it })
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    BookclubViewModeToggle(viewMode, copy.text("libraryGridView"), copy.text("libraryListView"))
                }
            }
            if (viewMode.value == BookclubViewMode.Grid) Column(verticalArrangement = Arrangement.spacedBy(BookclubLibraryCardMetric.gridGap)) {
                visible.chunked(BookclubLibraryCardMetric.gridColumnCount).forEach { row -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BookclubLibraryCardMetric.gridGap), verticalAlignment = Alignment.Top) {
                    row.forEach { book -> Box(Modifier.weight(1f)) { ClubBookRow(club, book, readings, statuses[book.id], copy, canStartReading, counts[book.id] ?: 0, leader == book.id, viewMode.value,
                        { onOpenBook(book.id) }, onStartReading, onResumeReading) } }
                    repeat(BookclubLibraryCardMetric.gridColumnCount - row.size) { Spacer(Modifier.weight(1f)) }
                } }
            } else Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
                visible.forEach { book -> ClubBookRow(club, book, readings, statuses[book.id], copy, canStartReading, counts[book.id] ?: 0, leader == book.id, viewMode.value,
                    { onOpenBook(book.id) }, onStartReading, onResumeReading) }
            }
        }
    }
}
