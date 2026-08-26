package com.bookclub.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.AppTab
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.Club
import com.bookclub.app.core.product.ClubBook
import com.bookclub.app.core.product.ClubReading
import com.bookclub.app.core.product.ClubSnapshot
import com.bookclub.app.core.product.LibraryEntry
import com.bookclub.app.core.product.LibraryFilter
import com.bookclub.app.core.product.ReadingStatus
import com.bookclub.app.core.product.SearchBook
import com.bookclub.app.ui.components.BookclubBadge
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubChip
import com.bookclub.app.ui.components.BookclubClubMark
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.components.BookclubProgressBar
import com.bookclub.app.ui.components.BookclubProgressDial
import com.bookclub.app.ui.components.BookclubSectionTitle
import com.bookclub.app.ui.components.BookclubSkeletonRows
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import java.time.LocalTime

@Composable
fun HomeScreen(
    state: BookclubUiState,
    user: AuthUser,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val library = state.product.library
    val active = library.entries.firstOrNull { it.status == ReadingStatus.Reading }
        ?: library.entries.firstOrNull { it.status == ReadingStatus.Paused }
        ?: library.entries.firstOrNull(LibraryEntry::isWantToRead)
    val focusClub = homeClubProjections(library.clubs, state.product.clubs.snapshots)
        .firstOrNull { it.viewerReading != null && it.viewerPage < it.viewerBook!!.book.pageCount }
        ?: homeClubProjections(library.clubs, state.product.clubs.snapshots).firstOrNull()

    BookclubPage {
        Column {
            Text(
                copy.text(
                    "homeGreeting",
                    language,
                    variant = when (LocalTime.now().hour) {
                        in 0..11 -> 1
                        in 12..17 -> 2
                        else -> 3
                    },
                ),
                style = BookclubThemeValues.type.bodyLarge,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
            Text(
                user.displayName,
                style = BookclubThemeValues.type.displayLarge,
                color = BookclubThemeValues.colors.primary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (library.isInitialLoad) {
            BookclubSkeletonRows(copy.text("homeLoading", language), rows = 3)
        } else {
            HomeStats(library.entries, copy, language)

            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                BookclubSectionTitle(copy.text("homeReadingSection", language))
                if (active == null) {
                    BookclubEmptyState(
                        title = copy.text("homeNoReadingTitle", language),
                        body = copy.text("homeNoReadingBody", language),
                        icon = Icons.Outlined.AutoStories,
                        action = copy.text("addFirstBook", language),
                        onAction = { actions.selectTab(AppTab.Search) },
                    )
                } else {
                    HomeReadingCard(active, copy, language, actions)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                BookclubSectionTitle(copy.text("homeClubSection", language))
                if (focusClub == null) {
                    BookclubEmptyState(
                        title = copy.text("noClubsTitle", language),
                        body = copy.text("noClubsBody", language),
                        icon = Icons.Outlined.Groups,
                        action = copy.text("clubsCreateAction", language),
                        onAction = { actions.openDetail(AppRoute.CreateClub) },
                    )
                } else {
                    HomeClubCard(focusClub, copy, language) {
                        actions.openDetail(AppRoute.Club(focusClub.club.id))
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeStats(entries: List<LibraryEntry>, copy: ProductCopy, language: ProductLanguage) {
    val onTheGo = entries.count { it.status == ReadingStatus.Reading || it.status == ReadingStatus.Paused }
    val want = entries.count(LibraryEntry::isWantToRead)
    val finished = entries.count(LibraryEntry::isFinished)
    val pages = entries.sumOf { it.currentPage.coerceAtLeast(0) }
    BookclubCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
            verticalAlignment = Alignment.Top,
        ) {
            HomeStat(onTheGo, copy.text("homeStatsReading", language), Modifier.weight(1f))
            HomeStat(want, copy.text("homeStatsWantToRead", language), Modifier.weight(1f))
            HomeStat(finished, copy.text("homeStatsFinished", language), Modifier.weight(1f))
            HomeStat(
                pages,
                copy.text("homeStatsPages", language),
                Modifier.weight(1f),
                BookclubThemeValues.colors.tertiary,
            )
        }
    }
}

@Composable
private fun HomeStat(value: Int, label: String, modifier: Modifier, color: Color = BookclubThemeValues.colors.onSurface) {
    Column(modifier) {
        Text(value.toString(), style = BookclubThemeValues.type.headlineMedium, color = color)
        Text(label, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
    }
}

@Composable
private fun HomeReadingCard(
    entry: LibraryEntry,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BookclubRadius.card),
        color = BookclubThemeValues.colors.surfaceContainerLowest,
        shadowElevation = 2.dp,
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { actions.openDetail(AppRoute.PersonalBook(entry.id)) }
                    .padding(BookclubSpace.cardPadding),
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
                verticalAlignment = Alignment.Top,
            ) {
                BookclubCover(entry.book.title, entry.book.normalizedCoverUrl, width = 76.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                    Text(entry.book.title, style = BookclubThemeValues.type.headlineSmall)
                    Text(
                        entry.book.authorLine,
                        style = BookclubThemeValues.type.bodyMedium,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BookclubThemeValues.colors.tertiary.copy(alpha = 0.10f))
                    .clickable(role = Role.Button) { actions.showSheet(ProductSheet.Page(entry.id)) }
                    .padding(horizontal = BookclubSpace.cardPadding, vertical = BookclubSpace.stackSm),
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        copy.text(if (entry.currentRecord != null) "bookUpdatePrompt" else "bookStartPrompt", language),
                        style = BookclubThemeValues.type.headlineSmall,
                    )
                    Text(
                        if (entry.currentRecord == null) {
                            copy.text(
                                "searchPageCount",
                                language,
                                parameters = mapOf("pages" to entry.pageCount.toString()),
                            )
                        } else {
                            pageLine(copy, language, entry.currentPage, entry.pageCount)
                        },
                        style = BookclubThemeValues.type.labelSmall,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                }
                BookclubProgressDial(
                    fraction = entry.fraction,
                    text = if (entry.currentRecord == null) "0%" else "${(entry.fraction * 100).toInt()}%",
                )
            }
        }
    }
}

private data class HomeClubProjection(
    val club: Club,
    val snapshot: ClubSnapshot?,
    val viewerReading: ClubReading?,
    val viewerBook: ClubBook?,
    val viewerPage: Int,
    val readerCount: Int,
)

private fun homeClubProjections(
    clubs: List<Club>,
    snapshots: Map<String, ClubSnapshot>,
): List<HomeClubProjection> = clubs.map { club ->
    val snapshot = snapshots[club.id]
    val latestByMember = snapshot?.readings.orEmpty()
        .filter(ClubReading::isOpen)
        .groupBy(ClubReading::clubMembershipId)
        .mapValues { (_, rows) -> rows.maxByOrNull { it.startedAt.orEmpty() }!! }
    val viewerReading = club.viewerMembership?.id?.let(latestByMember::get)
    val viewerBook = viewerReading?.let { reading -> snapshot?.books?.firstOrNull { it.id == reading.clubBookId } }
    HomeClubProjection(
        club = club,
        snapshot = snapshot,
        viewerReading = viewerReading,
        viewerBook = viewerBook,
        viewerPage = viewerReading?.trackedPages ?: 0,
        readerCount = viewerBook?.let { book -> latestByMember.values.count { it.clubBookId == book.id }.coerceAtLeast(1) } ?: 1,
    )
}

@Composable
private fun HomeClubCard(
    projection: HomeClubProjection,
    copy: ProductCopy,
    language: ProductLanguage,
    onOpen: () -> Unit,
) {
    val memberCount = projection.snapshot?.memberships?.count { it.state == "active" } ?: 0
    val bookCount = projection.snapshot?.books?.size ?: 0
    BookclubCard(onClick = onOpen) {
        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.Top) {
            BookclubClubMark(projection.club.name, projection.club.image)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                Text(projection.club.name, style = BookclubThemeValues.type.headlineSmall)
                Text(
                    clubSummary(copy, language, memberCount, bookCount),
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
                projection.club.description?.takeIf(String::isNotBlank)?.let {
                    Text(
                        it,
                        style = BookclubThemeValues.type.labelSmall,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, modifier = Modifier.size(18.dp))
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BookclubThemeValues.colors.primary.copy(alpha = 0.06f), RoundedCornerShape(BookclubRadius.card))
                .padding(BookclubSpace.cardPadding),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
            verticalAlignment = Alignment.Top,
        ) {
            val clubBook = projection.viewerBook
            if (clubBook == null) {
                BookclubCover("", null, width = 64.dp)
                Text(
                    copy.text("clubNoBookYet", language),
                    modifier = Modifier.weight(1f),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            } else {
                BookclubCover(clubBook.book.title, clubBook.book.normalizedCoverUrl, width = 64.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                    Text(clubBook.book.title, style = BookclubThemeValues.type.bodyMedium, maxLines = 2)
                    Text(
                        clubBook.book.authorLine,
                        style = BookclubThemeValues.type.labelSmall,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                    Text(
                        if (projection.readerCount == 1) copy.text("clubYouAreReading", language)
                        else copy.text(
                            "clubActiveReaderCount",
                            language,
                            variant = 2,
                            parameters = mapOf("count" to projection.readerCount.toString()),
                        ),
                        style = BookclubThemeValues.type.labelSmall,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                    BookclubProgressBar(
                        fraction = if (clubBook.book.pageCount <= 0) 0f
                        else projection.viewerPage.toFloat() / clubBook.book.pageCount.toFloat(),
                        label = pageLine(copy, language, projection.viewerPage, clubBook.book.pageCount),
                    )
                }
            }
        }
    }
}

@Composable
fun LibraryScreen(state: BookclubUiState, copy: ProductCopy, actions: BookclubActions) {
    val library = state.product.library
    val language = state.language
    val entries = libraryEntries(library.entries, library.filter)

    BookclubPage(
        isRefreshing = library.isLoading && !library.isInitialLoad,
        onRefresh = { actions.loadProduct(true) },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                copy.text("libraryTitle", language),
                modifier = Modifier.weight(1f),
                style = BookclubThemeValues.type.headlineLarge,
            )
            Surface(
                shape = RoundedCornerShape(BookclubRadius.pill),
                color = BookclubThemeValues.colors.surfaceContainerLow,
            ) {
                Row {
                    IconButton(onClick = { actions.setLibraryGrid(true) }) {
                        Icon(
                            Icons.Outlined.GridView,
                            contentDescription = copy.text("libraryGridView", language),
                            tint = if (library.showsGrid) BookclubThemeValues.colors.primary
                            else BookclubThemeValues.colors.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { actions.setLibraryGrid(false) }) {
                        Icon(
                            Icons.Outlined.ViewList,
                            contentDescription = copy.text("libraryListView", language),
                            tint = if (!library.showsGrid) BookclubThemeValues.colors.primary
                            else BookclubThemeValues.colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        when {
            library.libraryLoadFailed -> BookclubEmptyState(
                title = copy.text("libraryEmptyTitle", language),
                body = copy.text("libraryLoadFailed", language),
                icon = Icons.Outlined.LibraryBooks,
                action = copy.text("libraryRetry", language),
                onAction = { actions.loadProduct(true) },
            )
            library.entries.isEmpty() && (library.isInitialLoad || library.isLoading) ->
                BookclubSkeletonRows(copy.text("libraryLoading", language), rows = 4)
            library.entries.isEmpty() -> BookclubEmptyState(
                title = copy.text("libraryEmptyTitle", language),
                body = copy.text("libraryEmptyBody", language),
                icon = Icons.Outlined.LibraryBooks,
                action = copy.text("addFirstBook", language),
                onAction = { actions.selectTab(AppTab.Search) },
            )
            else -> {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
                ) {
                    LibraryFilter.entries.forEach { filter ->
                        BookclubChip(
                            label = libraryFilterLabel(copy, language, filter),
                            selected = library.filter == filter,
                            onClick = { actions.selectLibraryFilter(filter) },
                        )
                    }
                }
                if (entries.isEmpty()) {
                    LibraryFilteredEmpty(library.filter, copy, language) { actions.selectTab(AppTab.Search) }
                } else if (library.showsGrid) {
                    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                        entries.chunked(2).forEach { rowEntries ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                                verticalAlignment = Alignment.Top,
                            ) {
                                rowEntries.forEach { entry ->
                                    LibraryTile(entry, copy, language, Modifier.weight(1f)) {
                                        actions.openDetail(AppRoute.PersonalBook(entry.id))
                                    }
                                }
                                if (rowEntries.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    BookclubCard {
                        entries.forEachIndexed { index, entry ->
                            LibraryListRow(entry, copy, language) {
                                actions.openDetail(AppRoute.PersonalBook(entry.id))
                            }
                            if (index != entries.lastIndex) {
                                Box(
                                    Modifier.fillMaxWidth().height(1.dp)
                                        .background(BookclubThemeValues.colors.outlineVariant)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun libraryEntries(entries: List<LibraryEntry>, filter: LibraryFilter): List<LibraryEntry> = when (filter) {
    LibraryFilter.Reading -> entries.filter { it.status == ReadingStatus.Reading || it.status == ReadingStatus.Unknown }
    LibraryFilter.Paused -> entries.filter { it.status == ReadingStatus.Paused }
    LibraryFilter.WantToRead -> entries.filter(LibraryEntry::isWantToRead)
    LibraryFilter.Finished -> entries.filter(LibraryEntry::isFinished)
    LibraryFilter.All -> entries
}

private fun libraryFilterLabel(copy: ProductCopy, language: ProductLanguage, filter: LibraryFilter): String = copy.text(
    when (filter) {
        LibraryFilter.Reading -> "libraryFilterReading"
        LibraryFilter.Paused -> "libraryFilterPaused"
        LibraryFilter.WantToRead -> "libraryFilterWantToRead"
        LibraryFilter.Finished -> "libraryFilterFinished"
        LibraryFilter.All -> "libraryFilterAll"
    },
    language,
)

@Composable
private fun LibraryFilteredEmpty(
    filter: LibraryFilter,
    copy: ProductCopy,
    language: ProductLanguage,
    onSearch: () -> Unit,
) {
    val titleKey = when (filter) {
        LibraryFilter.Reading -> "libraryReadingEmptyTitle"
        LibraryFilter.Paused -> "libraryPausedEmptyTitle"
        LibraryFilter.WantToRead -> "libraryWantToReadEmptyTitle"
        LibraryFilter.Finished -> "libraryFinishedEmptyTitle"
        LibraryFilter.All -> "libraryEmptyTitle"
    }
    BookclubCard {
        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.Top) {
            Box(
                Modifier.size(48.dp).background(BookclubThemeValues.accents.cobalt.fill, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.LibraryBooks, contentDescription = null, tint = BookclubThemeValues.accents.cobalt.ink)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                Text(copy.text(titleKey, language), style = BookclubThemeValues.type.headlineSmall)
                Text(
                    copy.text("libraryFilterEmptyBody", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
        }
        Button(onClick = onSearch, shape = RoundedCornerShape(BookclubRadius.pill)) {
            Icon(Icons.Outlined.Search, contentDescription = null)
            Spacer(Modifier.width(BookclubSpace.s1))
            Text(copy.text("libraryFilterSearchAction", language))
        }
    }
}

@Composable
private fun LibraryTile(
    entry: LibraryEntry,
    copy: ProductCopy,
    language: ProductLanguage,
    modifier: Modifier,
    onOpen: () -> Unit,
) {
    Surface(
        modifier = modifier.clickable(role = Role.Button, onClick = onOpen),
        shape = RoundedCornerShape(BookclubRadius.card),
        color = BookclubThemeValues.colors.surfaceContainerLowest,
        shadowElevation = 1.dp,
    ) {
        Column(Modifier.padding(BookclubSpace.stackSm), verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubCover(
                entry.book.title,
                entry.book.normalizedCoverUrl,
                modifier = Modifier.fillMaxWidth(),
                width = 160.dp,
            )
            Column {
                Text(entry.book.title, style = BookclubThemeValues.type.labelBold, maxLines = 2)
                Text(
                    entry.book.authorLine,
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            LibraryStatus(entry, copy, language)
        }
    }
}

@Composable
private fun LibraryListRow(
    entry: LibraryEntry,
    copy: ProductCopy,
    language: ProductLanguage,
    onOpen: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpen)
            .padding(vertical = BookclubSpace.stackSm),
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BookclubCover(entry.book.title, entry.book.normalizedCoverUrl, width = 52.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            Text(entry.book.title, style = BookclubThemeValues.type.bodyMedium, maxLines = 2)
            Text(
                entry.book.authorLine,
                style = BookclubThemeValues.type.labelSmall,
                color = BookclubThemeValues.colors.onSurfaceVariant,
                maxLines = 1,
            )
            LibraryStatus(entry, copy, language)
        }
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun LibraryStatus(entry: LibraryEntry, copy: ProductCopy, language: ProductLanguage) {
    when {
        entry.isFinished -> Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = BookclubThemeValues.colors.tertiary,
                modifier = Modifier.size(BookclubIconSize.small),
            )
            Spacer(Modifier.width(BookclubSpace.micro))
            Text(
                copy.text("libraryFinishedBadge", language),
                style = BookclubThemeValues.type.labelSmall,
                color = BookclubThemeValues.colors.tertiary,
            )
        }
        entry.currentRecord != null -> BookclubProgressBar(entry.fraction, Modifier.fillMaxWidth())
        else -> Text(
            copy.text("bookStatusWantToRead", language),
            style = BookclubThemeValues.type.labelSmall,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
    }
}

@Composable
fun SearchScreen(state: BookclubUiState, copy: ProductCopy, actions: BookclubActions) {
    val language = state.language
    val search = state.product.search
    BookclubPage {
        Text(copy.text("searchTitle", language), style = BookclubThemeValues.type.headlineLarge)
        OutlinedTextField(
            value = search.term,
            onValueChange = actions.updateSearchTerm,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(copy.text("searchPlaceholder", language)) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = if (search.term.isNotEmpty()) {
                {
                    IconButton(onClick = { actions.updateSearchTerm("") }) {
                        Icon(Icons.Outlined.Clear, contentDescription = copy.text("searchClear", language))
                    }
                }
            } else null,
            singleLine = true,
            shape = RoundedCornerShape(BookclubRadius.input),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { actions.submitSearch() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = BookclubThemeValues.colors.primary,
                unfocusedBorderColor = BookclubThemeValues.colors.outlineVariant,
                focusedContainerColor = BookclubThemeValues.colors.surfaceContainerLowest,
                unfocusedContainerColor = BookclubThemeValues.colors.surfaceContainerLowest,
            ),
        )
        search.addErrorMessage?.let { BookclubNotice(it, true) }

        when {
            search.errorMessage != null -> BookclubNotice(search.errorMessage, true)
            search.isSearching && search.results.isEmpty() ->
                BookclubSkeletonRows(copy.text("searchLoading", language), rows = 3)
            search.results.isNotEmpty() -> {
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
                    search.results.forEach { item ->
                        SearchResultCard(item, state, copy, actions)
                    }
                }
                when {
                    search.isLoadingMore -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = BookclubThemeValues.colors.primary)
                    }
                    search.hasNextPage -> BookclubButton(
                        copy.text("searchLoadMore", language),
                        actions.loadMoreSearch,
                        variant = BookclubButtonVariant.Ghost,
                    )
                }
            }
            search.submittedTerm.isEmpty() -> BookclubEmptyState(
                title = copy.text("searchIdleTitle", language),
                body = copy.text("searchIdleBody", language),
                icon = Icons.Outlined.Search,
            )
            else -> Text(
                copy.text(
                    "searchNoResults",
                    language,
                    parameters = mapOf("term" to search.submittedTerm),
                ),
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SearchResultCard(
    item: SearchBook,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val search = state.product.search
    val owned = isOwned(item, state.product.library.entries) || item.id in search.addedIds
    val adding = search.addingId == item.id
    BookclubCard {
        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.Top) {
            BookclubCover(
                item.title,
                item.normalizedCoverUrl,
                modifier = Modifier.clickable(role = Role.Button) { actions.openSearchDetail(item.id) },
                width = 60.dp,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(
                        Modifier.weight(1f).clickable(role = Role.Button) { actions.openSearchDetail(item.id) },
                        verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
                    ) {
                        Text(item.title, style = BookclubThemeValues.type.headlineSmall)
                        Text(
                            item.authorLine,
                            style = BookclubThemeValues.type.labelSmall,
                            color = BookclubThemeValues.colors.onSurfaceVariant,
                            maxLines = 2,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1), verticalAlignment = Alignment.CenterVertically) {
                            item.pageCount?.takeIf { it > 0 }?.let {
                                Text(
                                    copy.text("searchPageCount", language, parameters = mapOf("pages" to it.toString())),
                                    style = BookclubThemeValues.type.labelSmall,
                                    color = BookclubThemeValues.colors.onSurfaceVariant,
                                )
                            }
                            item.averageRatingValue?.let { SearchRatingBadge(it) }
                        }
                    }
                    IconButton(onClick = { actions.openSearchDetail(item.id) }) {
                        Icon(
                            Icons.Outlined.Info,
                            contentDescription = copy.text("searchDetailsAction", language),
                            tint = BookclubThemeValues.colors.primary,
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    SearchAddControl(item, owned, adding, search.addingId != null, copy, language, actions)
                }
            }
        }
    }
}

@Composable
private fun SearchAddControl(
    item: SearchBook,
    owned: Boolean,
    adding: Boolean,
    addingAny: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    when {
        owned -> Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = BookclubThemeValues.colors.primary)
            Spacer(Modifier.width(BookclubSpace.micro))
            Text(copy.text("searchAdded", language), style = BookclubThemeValues.type.labelBold, color = BookclubThemeValues.colors.primary)
        }
        adding -> CircularProgressIndicator(Modifier.size(24.dp), color = BookclubThemeValues.colors.primary)
        item.isAddable -> Button(
            onClick = { actions.addSearchBook(item.id) },
            enabled = !addingAny,
            shape = RoundedCornerShape(BookclubRadius.pill),
            colors = ButtonDefaults.buttonColors(
                containerColor = BookclubThemeValues.colors.primaryFixed,
                contentColor = BookclubThemeValues.colors.onPrimaryFixedVariant,
            ),
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(BookclubIconSize.small))
            Spacer(Modifier.width(BookclubSpace.micro))
            Text(copy.text("searchAddAction", language))
        }
        else -> Text(
            copy.text("searchNotAddable", language),
            style = BookclubThemeValues.type.labelSmall,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
    }
}

@Composable
fun SearchBookDetailScreen(
    searchBookId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val item = state.product.search.results.firstOrNull { it.id == searchBookId }
    val language = state.language
    if (item == null) {
        BookclubPage {
            DetailBack(copy.text("backAction", language), actions.closeDetail)
            BookclubNotice(copy.text("searchFailed", language), true)
        }
        return
    }
    val owned = isOwned(item, state.product.library.entries) || item.id in state.product.search.addedIds
    val adding = state.product.search.addingId == item.id
    BookclubPage {
        DetailBack(copy.text("backAction", language), actions.closeDetail)
        Text(copy.text("searchDetailsTitle", language), style = BookclubThemeValues.type.labelBold, color = BookclubThemeValues.colors.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.Top) {
            BookclubCover(item.title, item.normalizedCoverUrl, width = 104.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                Text(item.title, style = BookclubThemeValues.type.headlineLarge)
                item.subtitle?.takeIf(String::isNotBlank)?.let {
                    Text(it, style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
                }
                Text(item.authorLine, style = BookclubThemeValues.type.labelBold, color = BookclubThemeValues.colors.primary)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
            item.publisher.takeIf(String::isNotBlank)?.let {
                DetailFact(copy.text("searchPublisherLabel", language), it, Modifier.weight(1f))
            }
            item.publishedYear?.let {
                DetailFact(copy.text("searchPublishedLabel", language), it, Modifier.weight(1f))
            }
            item.pageCount?.takeIf { it > 0 }?.let {
                DetailFact(
                    copy.text("searchPagesLabel", language),
                    copy.text("searchPageCount", language, parameters = mapOf("pages" to it.toString())),
                    Modifier.weight(1f),
                )
            }
        }
        item.readableDescription?.let {
            BookclubSectionTitle(copy.text("searchDescriptionTitle", language))
            Text(it, style = BookclubThemeValues.type.bodyMedium)
        }
        item.isbnLine?.let { DetailLine(copy.text("searchIsbnLabel", language), it) }
        item.language?.takeIf(String::isNotBlank)?.let { DetailLine(copy.text("searchLanguageLabel", language), it.uppercase()) }
        (item.mainCategory?.takeIf(String::isNotBlank) ?: item.categories.firstOrNull())?.let {
            DetailLine(copy.text("searchCategoryLabel", language), it)
        }
        if (item.categories.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
            ) {
                item.categories.forEach { category ->
                    BookclubChip(category, false, onClick = {})
                }
            }
        }
        item.averageRatingValue?.let { rating ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                SearchRatingBadge(rating)
                item.ratingsCount?.takeIf { it > 0 }?.let { count ->
                    Text(
                        copy.text(
                            "searchRatingCount",
                            language,
                            variant = if (count == 1) 1 else 2,
                            parameters = mapOf("count" to count.toString()),
                        ),
                        style = BookclubThemeValues.type.labelSmall,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                }
            }
        }
        BookclubButton(
            label = when {
                owned -> copy.text("searchAdded", language)
                adding -> copy.text("searchAdding", language)
                else -> copy.text("searchAddAction", language)
            },
            onClick = { actions.addSearchBook(item.id) },
            enabled = !owned && !adding && state.product.search.addingId == null && item.isAddable,
            isLoading = adding,
        )
    }
}

@Composable
private fun DetailBack(label: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth()) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = label)
        }
    }
}

@Composable
private fun DetailFact(title: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(title, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
        Text(value, style = BookclubThemeValues.type.labelBold)
    }
}

@Composable
private fun DetailLine(title: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        Text(title, style = BookclubThemeValues.type.labelBold, color = BookclubThemeValues.colors.onSurfaceVariant)
        Text(value, modifier = Modifier.weight(1f), style = BookclubThemeValues.type.bodyMedium)
    }
}

@Composable
private fun SearchRatingBadge(value: Double) {
    Surface(
        color = BookclubThemeValues.accents.amber.fill,
        contentColor = BookclubThemeValues.accents.amber.ink,
        shape = RoundedCornerShape(BookclubRadius.pill),
    ) {
        Text(
            "★ ${formatRating(value)}",
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            style = BookclubThemeValues.type.labelSmall,
        )
    }
}

private fun isOwned(item: SearchBook, entries: List<LibraryEntry>): Boolean = entries.any { entry ->
    item.bookId?.let { it == entry.book.id } == true ||
        (!item.externalId.isNullOrBlank() && item.externalId == entry.book.externalId)
}

private fun pageLine(copy: ProductCopy, language: ProductLanguage, page: Int, total: Int): String = copy.text(
    "homePageOf",
    language,
    parameters = mapOf("page" to page.toString(), "total" to total.toString()),
)

private fun clubSummary(
    copy: ProductCopy,
    language: ProductLanguage,
    members: Int,
    books: Int,
): String {
    val memberText = copy.text(
        "clubMemberCount",
        language,
        variant = if (members == 1) 1 else 2,
        parameters = mapOf("count" to members.toString()),
    )
    val bookText = copy.text(
        "clubBookCount",
        language,
        variant = if (books == 1) 1 else 2,
        parameters = mapOf("count" to books.toString()),
    )
    return "$memberText · $bookText"
}

private fun formatRating(value: Double): String = if (value % 1.0 == 0.0) {
    value.toInt().toString()
} else {
    String.format("%.1f", value)
}
