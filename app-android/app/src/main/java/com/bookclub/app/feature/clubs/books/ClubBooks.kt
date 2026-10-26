package com.bookclub.app.feature.clubs.books

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.books.models.*
import com.bookclub.app.feature.clubs.books.components.*
import com.bookclub.app.feature.library.store.LibraryStore
import com.bookclub.app.feature.userbook.models.ReadingStatus
import com.bookclub.app.ui.LocalDismiss
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClubBooks(club: APIClub, books: List<APIClubBook>, readings: List<APIClubReading>, store: LibraryStore, copy: BookclubCopy,
    canStartReading: Boolean, canAddBook: Boolean, onOpenBook: (String) -> Unit, onAddBook: () -> Unit,
    onStartReading: (APIClubBook) -> Unit, onResumeReading: (APIClubReading) -> Unit, isShowingBookDrawer: MutableState<Boolean>) {
    val library by store.state.collectAsState()
    val statuses = viewerStatuses(books, library.books)
    val ordered = books.sortedBy(::bookRank)
    val current = ordered.filter { it.state != "past_read" }; val past = ordered.filter { it.state == "past_read" }
    val counts = latestOpenClubReadingsByMembership(readings).values.groupingBy { it.clubBookId }.eachCount()
    val leader = leadingBookID(counts)
    var pendingOpenBookID by remember { mutableStateOf<String?>(null) }
    var pendingStartBook by remember { mutableStateOf<APIClubBook?>(null) }
    var pendingResumeReading by remember { mutableStateOf<APIClubReading?>(null) }
    var lastClubID by remember { mutableStateOf(club.id) }
    LaunchedEffect(club.id) {
        if (club.id != lastClubID) { lastClubID = club.id; isShowingBookDrawer.value = false; pendingOpenBookID = null; pendingStartBook = null; pendingResumeReading = null }
    }
    LaunchedEffect(isShowingBookDrawer.value) {
        if (!isShowingBookDrawer.value) {
            withFrameNanos { }
            val resume = pendingResumeReading; val start = pendingStartBook; val open = pendingOpenBookID
            when { resume != null -> { pendingResumeReading = null; onResumeReading(resume) }; start != null -> { pendingStartBook = null; onStartReading(start) }; open != null -> { pendingOpenBookID = null; onOpenBook(open) } }
        }
    }
    if (current.isEmpty()) {
        if (past.isEmpty()) BookclubEmptyState(copy.text("clubNoBooksTitle"), copy.text("clubNoBooks"), Icons.Outlined.AutoStories,
            accent = BookclubThemeValues.accents.cobalt, action = copy.text("clubAddBookAction").takeIf { canAddBook }, onAction = onAddBook.takeIf { canAddBook })
    } else Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        BookclubSectionTitle(copy.text("clubAddBookMode"))
        when (ClubBookCollectionPresentation.resolve(current.size)) {
            ClubBookCollectionPresentation.Empty -> Unit
            ClubBookCollectionPresentation.Single -> current.firstOrNull()?.let { ClubBookRow(club, it, readings, statuses[it.id], copy, canStartReading, counts[it.id] ?: 0, leader == it.id,
                onOpen = null, onStartReading = onStartReading, onResumeReading = onResumeReading) }
            ClubBookCollectionPresentation.Deck -> Box(Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = rememberBookclubPressIndication(RectangleShape, null, null),
                onClick = { isShowingBookDrawer.value = true })) { ClubBookDeckCard(current, current.size, copy) }
        }
    }
    if (past.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        BookclubSectionTitle(copy.text("clubPastReadsTitle"), count = past.size)
        past.forEach { book -> ClubBookRow(club, book, readings, statuses[book.id], copy, canStartReading, counts[book.id] ?: 0, leader == book.id,
            onOpen = { onOpenBook(book.id) }, onStartReading = onStartReading, onResumeReading = onResumeReading) }
    }
    if (isShowingBookDrawer.value) ModalBottomSheet(onDismissRequest = { isShowingBookDrawer.value = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

        CompositionLocalProvider(LocalDismiss provides { isShowingBookDrawer.value = false }) {
            ClubBooksDrawer(copy.text("clubBooksTitle"), copy.text("closeAction")) {
                ClubBookCollectionDrawerContent(club, books, readings, store, copy, canStartReading,
                    { pendingOpenBookID = it; isShowingBookDrawer.value = false },
                    { pendingStartBook = it; isShowingBookDrawer.value = false },
                    { pendingResumeReading = it; isShowingBookDrawer.value = false })
            }
        }
    }
}
internal fun bookRank(book: APIClubBook) = when (book.state) { "available" -> 0; "archived" -> 2; "past_read" -> 3; else -> 1 }
internal fun leadingBookID(counts: Map<String, Int>) = counts.entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key }).firstOrNull()?.key
internal fun viewerStatuses(books: List<APIClubBook>, library: List<com.bookclub.app.feature.library.models.LibraryBook>): Map<String, ReadingStatus> {
    val byBookID = linkedMapOf<String, ReadingStatus>(); val byExternalID = linkedMapOf<String, ReadingStatus>()
    library.forEach { entry -> entry.status?.let { status -> byBookID[entry.book.id] = status; entry.book.externalId?.takeIf { it.isNotEmpty() }?.let { byExternalID[it] = status } } }
    return books.mapNotNull { book -> (byBookID[book.book.id] ?: book.book.externalId?.let { byExternalID[it] })?.let { book.id to it } }.toMap()
}
