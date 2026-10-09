package com.bookclub.app.ui

import com.bookclub.app.R
import com.bookclub.app.ui.theme.BookclubAccent
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.components.BookclubSearchLoadingRows
import com.bookclub.app.ui.components.BookclubSkeletonCircle
import com.bookclub.app.ui.components.BookclubSkeletonCover
import com.bookclub.app.ui.components.BookclubSkeletonLine
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DateRangePickerState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.bookclub.app.core.product.ClubSummary
import com.bookclub.app.core.product.LibraryEntry
import com.bookclub.app.core.product.LibraryFilter
import com.bookclub.app.core.product.LibraryQuery
import com.bookclub.app.core.product.ReadingStatus
import com.bookclub.app.core.product.SearchBook
import com.bookclub.app.ui.components.BookclubBackHeader
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubStatStrip
import com.bookclub.app.ui.components.BookclubStatTileSpec
import com.bookclub.app.ui.components.BookclubChip
import com.bookclub.app.ui.components.BookclubClubMark
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.components.BookclubEmptyStateSideArt
import com.bookclub.app.ui.components.BookclubEmptyStateTone
import com.bookclub.app.ui.components.BookclubIconButton
import com.bookclub.app.ui.components.BookclubIdentityName
import com.bookclub.app.ui.components.BookclubCommunityRating
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.components.BookclubProgressBar
import com.bookclub.app.ui.components.BookclubProgressDial
import com.bookclub.app.ui.components.BookclubRatingBadge
import com.bookclub.app.ui.components.BookclubSectionTitle
import com.bookclub.app.ui.components.BookclubSearchField
import com.bookclub.app.ui.components.BookclubStatusBadge
import com.bookclub.app.ui.components.BookclubStatusBadgeTone
import com.bookclub.app.ui.components.BookclubViewModeToggle
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubEmphasis
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubLibraryCardMetric
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.PageBackdrop
import com.bookclub.app.ui.theme.BookclubProgressBarMetric
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubShadows
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import java.time.LocalTime
import java.time.LocalDate
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale
import android.content.res.Configuration
import android.os.LocaleList
import kotlinx.coroutines.flow.collectLatest

@Composable
fun HomeScreen(
    state: BookclubUiState,
    user: AuthUser,
    copy: ProductCopy,
    actions: BookclubActions,
    greetingHour: Int = LocalTime.now().hour,
) {
    RecompositionProbe("HomeScreen")
    val language = state.language
    val library = state.product.library
    // Derived once per input change: a new list instance per recomposition would defeat the
    // carousels' skipping (unstable params compare by identity) on every streak page.
    val homeReadings = remember(library.entries) { homeReadingEntries(library.entries) }
    val clubSummaries = state.product.clubs.summaries
    val clubSnapshots = state.product.clubs.snapshots
    val homeClubs = remember(library.clubs, clubSummaries, clubSnapshots) {
        homeClubProjectionOrder(homeClubProjections(library.clubs, clubSummaries, clubSnapshots))
    }

    BookclubPage(
        flow = BookclubPageFlow.Page,
        backdrop = PageBackdrop.Home,
        backdropExtent = com.bookclub.app.ui.theme.BookclubPageBackdropExtent.Content,
    ) {
        Column {
            Text(
                homeGreetingText(copy, language, homeReadings, greetingHour),
                modifier = Modifier.fillMaxWidth(),
                style = BookclubThemeValues.type.bodyLarge,
                color = BookclubThemeValues.colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            BookclubIdentityName(
                name = user.displayName,
                color = BookclubThemeValues.colors.primary,
            )
        }

        if (library.isInitialLoad && library.entries.isEmpty() && library.clubs.isEmpty()) {
            HomeLoadingState(copy.text("homeLoading", language))
        } else {
            HomeStats(library.entries, copy, language, actions)

            HomeStreakSection(state.product.streak, copy, language, actions, library.entries)

            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                HomeReadingCarousel(
                    entries = homeReadings,
                    copy = copy,
                    language = language,
                    operationErrors = library.operationErrors,
                    actions = actions,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                HomeClubCarousel(
                    projections = homeClubs,
                    copy = copy,
                    language = language,
                    actions = actions,
                )
            }

            HomeBadgesPreview(language, state.product.badges, copy, actions)
        }
    }
}

internal fun homeGreetingVariant(hour: Int): Int = when (hour) {
    in 5..11 -> 1
    in 12..17 -> 2
    else -> 3
}

internal fun homeGreetingText(
    copy: ProductCopy,
    language: ProductLanguage,
    readings: List<LibraryEntry>,
    hour: Int,
): String {
    val activeReading = readings.firstOrNull {
        it.status == ReadingStatus.Reading || it.status == ReadingStatus.Paused
    }
    return activeReading?.let {
        copy.text(
            "homeGreetingResume",
            language,
            parameters = mapOf("title" to it.book.title),
        )
    } ?: copy.text(
        "homeGreeting",
        language,
        variant = homeGreetingVariant(hour),
    )
}

/** Home keeps one live status group together, then falls back to one next book. */
internal fun homeReadingEntries(entries: List<LibraryEntry>): List<LibraryEntry> {
    val reading = entries.filter { it.status == ReadingStatus.Reading }
    if (reading.isNotEmpty()) return reading

    val paused = entries.filter { it.status == ReadingStatus.Paused }
    if (paused.isNotEmpty()) return paused

    return entries.firstOrNull(LibraryEntry::isWantToRead)?.let(::listOf).orEmpty()
}

internal fun reconcileHomeSelection(ids: List<String>, selectedID: String?): String? =
    selectedID?.takeIf(ids::contains) ?: ids.firstOrNull()

private fun homeSectionCounterAccessibility(
    copy: ProductCopy,
    language: ProductLanguage,
    index: Int,
    total: Int,
): String = copy.text(
    "homeCarouselPageAccessibility",
    language,
    parameters = mapOf("page" to (index + 1).toString(), "total" to total.toString()),
)

@Composable
private fun HomeSectionTitle(
    title: String,
    count: Int?,
    pageIndex: Int?,
    pageCount: Int?,
    pageAccessibility: String?,
) {
    Row(
        modifier = Modifier.fillMaxWidth().semantics { heading() },
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
        ) {
            Text(
                title,
                modifier = Modifier.weight(1f, fill = false).alignByBaseline(),
                style = BookclubThemeValues.type.headlineLarge,
                color = BookclubThemeValues.colors.onSurface,
            )
            if (pageCount == null) {
                count?.let {
                    Text(
                        it.toString(),
                        modifier = Modifier.alignByBaseline(),
                        style = BookclubThemeValues.type.labelSmall,
                        color = BookclubThemeValues.colors.onSurface.copy(alpha = BookclubEmphasis.sectionHeaderCountOpacity),
                    )
                }
            }
        }
        pageCount?.takeIf { it > 1 }?.let { total ->
            Row(
                modifier = Modifier.clearAndSetSemantics {
                    contentDescription = pageAccessibility ?: ""
                },
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(total) { index ->
                    Box(
                        modifier = Modifier
                            .size(BookclubSpace.detailMetadataGap)
                            .background(
                                color = if (index == pageIndex) {
                                    BookclubThemeValues.colors.onSurface
                                } else {
                                    BookclubThemeValues.colors.onSurfaceVariant.copy(
                                        alpha = BookclubEmphasis.homeCarouselInactiveDotOpacity,
                                    )
                                },
                                shape = CircleShape,
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeReadingCarousel(
    entries: List<LibraryEntry>,
    copy: ProductCopy,
    language: ProductLanguage,
    operationErrors: Map<String, String>,
    actions: BookclubActions,
) {
    RecompositionProbe("HomeReadingCarousel")
    val pagerState = rememberPagerState(pageCount = { entries.size })
    var selectedID by remember { mutableStateOf<String?>(null) }
    val ids = entries.map(LibraryEntry::id)
    val selectedIndex = ids.indexOf(selectedID).takeIf { it >= 0 } ?: 0

    LaunchedEffect(ids) {
        val validID = reconcileHomeSelection(ids, selectedID)
        selectedID = validID
        val target = validID?.let(ids::indexOf) ?: 0
        if (entries.isNotEmpty() && pagerState.currentPage != target) {
            pagerState.scrollToPage(target)
        }
    }
    LaunchedEffect(pagerState, ids) {
        snapshotFlow { pagerState.currentPage }.collectLatest { page ->
            entries.getOrNull(page)?.let { selectedID = it.id }
        }
    }

    HomeSectionTitle(
        title = copy.text("homeReadingSection", language),
        count = entries.size,
        pageIndex = selectedIndex.takeIf { entries.size > 1 },
        pageCount = entries.size.takeIf { it > 1 },
        pageAccessibility = entries.size.takeIf { it > 1 }?.let {
            homeSectionCounterAccessibility(copy, language, selectedIndex, it)
        },
    )

    if (entries.isEmpty()) {
        BookclubEmptyState(
            title = copy.text("homeNoReadingTitle", language),
            body = copy.text("homeNoReadingBody", language),
            icon = Icons.Outlined.AutoStories,
            action = copy.text("addFirstBook", language),
            onAction = { actions.selectTab(AppTab.Search) },
            sideArt = BookclubEmptyStateSideArt.Reading,
        )
    } else if (entries.size == 1) {
        val entry = entries.single()
        HomeReadingCard(
            entry = entry,
            copy = copy,
            language = language,
            errorMessage = operationErrors[entry.id],
            actions = actions,
        )
    } else {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 0,
            modifier = Modifier.fillMaxWidth(),
            // Inset each page and gap them apart so the card's elevation shadow blurs
            // into the gutter instead of being clipped square at the page boundary or
            // covered by the next card's edge.
            contentPadding = PaddingValues(horizontal = BookclubSpace.gutter),
            pageSpacing = BookclubSpace.gutter,
            verticalAlignment = Alignment.Top,
            key = { page -> entries[page].id },
        ) { page ->
            val entry = entries[page]
            HomeReadingCard(
                entry = entry,
                copy = copy,
                language = language,
                errorMessage = operationErrors[entry.id],
                actions = actions,
            )
        }
    }
}

@Composable
private fun HomeClubCarousel(
    projections: List<HomeClubProjection>,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    RecompositionProbe("HomeClubCarousel")
    val pagerState = rememberPagerState(pageCount = { projections.size })
    var selectedID by remember { mutableStateOf<String?>(null) }
    val ids = projections.map { it.club.id }
    val selectedIndex = ids.indexOf(selectedID).takeIf { it >= 0 } ?: 0

    LaunchedEffect(ids) {
        val validID = reconcileHomeSelection(ids, selectedID)
        selectedID = validID
        val target = validID?.let(ids::indexOf) ?: 0
        if (projections.isNotEmpty() && pagerState.currentPage != target) {
            pagerState.scrollToPage(target)
        }
    }
    LaunchedEffect(pagerState, ids) {
        snapshotFlow { pagerState.currentPage }.collectLatest { page ->
            projections.getOrNull(page)?.let { selectedID = it.club.id }
        }
    }

    HomeSectionTitle(
        title = copy.text("homeClubSection", language),
        count = projections.size,
        pageIndex = selectedIndex.takeIf { projections.size > 1 },
        pageCount = projections.size.takeIf { it > 1 },
        pageAccessibility = projections.size.takeIf { it > 1 }?.let {
            homeSectionCounterAccessibility(copy, language, selectedIndex, it)
        },
    )

    if (projections.isEmpty()) {
        BookclubEmptyState(
            title = copy.text("noClubsTitle", language),
            body = copy.text("noClubsBody", language),
            icon = Icons.Outlined.Groups,
            accent = BookclubThemeValues.accents.lagoon,
            action = copy.text("clubsCreateAction", language),
            onAction = { actions.openDetail(AppRoute.CreateClub) },
            sideArt = BookclubEmptyStateSideArt.Club,
        )
    } else if (projections.size == 1) {
        val projection = projections.single()
        HomeClubCard(
            projection = projection,
            copy = copy,
            language = language,
            onOpen = { actions.openDetail(AppRoute.Club(projection.club.id)) },
            onReopen = {
                actions.showSheet(ProductSheet.ClubLifecycle(projection.club.id, "reopen"))
            },
        )
    } else {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 0,
            modifier = Modifier.fillMaxWidth(),
            // Inset each page and gap them apart so the card's elevation shadow blurs
            // into the gutter instead of being clipped square at the page boundary or
            // covered by the next card's edge.
            contentPadding = PaddingValues(horizontal = BookclubSpace.gutter),
            pageSpacing = BookclubSpace.gutter,
            verticalAlignment = Alignment.Top,
            key = { page -> projections[page].club.id },
        ) { page ->
            val projection = projections[page]
            HomeClubCard(
                projection = projection,
                copy = copy,
                language = language,
                onOpen = { actions.openDetail(AppRoute.Club(projection.club.id)) },
                onReopen = {
                    actions.showSheet(ProductSheet.ClubLifecycle(projection.club.id, "reopen"))
                },
            )
        }
    }
}

@Composable
internal fun HomeLoadingState(label: String) {
    val type = BookclubThemeValues.type
    Column(
        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackLg),
    ) {
        BookclubCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm), verticalAlignment = Alignment.Top) {
                repeat(4) {
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        BookclubSkeletonLine(type.headlineMedium, width = BookclubSpace.stackMd)
                        BookclubSkeletonLine(type.labelSmall)
                    }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubSkeletonLine(type.headlineLarge, width = BookclubSpace.s6 * 3)
            BookclubCard(contentPadding = BookclubSpace.zero, contentSpacing = BookclubSpace.zero) {
                Row(
                    Modifier.padding(BookclubSpace.cardPaddingLg),
                    horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
                    verticalAlignment = Alignment.Top,
                ) {
                    BookclubSkeletonCover(BookclubCoverMetric.heroWidth)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                        BookclubSkeletonLine(type.headlineSmall)
                        BookclubSkeletonLine(type.headlineSmall, width = BookclubSpace.s6 * 2)
                        BookclubSkeletonLine(type.bodyMedium)
                    }
                }
                BookclubDivider()
                Row(
                    Modifier.padding(horizontal = BookclubSpace.cardPaddingLg, vertical = BookclubSpace.stackSm),
                    horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                        BookclubSkeletonLine(type.headlineSmall)
                        BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6 * 2)
                    }
                    BookclubSkeletonCircle(BookclubSpace.readingDial)
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubSkeletonLine(type.headlineLarge, width = BookclubSpace.s6 * 2)
            BookclubCard(contentSpacing = BookclubSpace.stackMd) {
                Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.Top) {
                    BookclubSkeletonCircle(BookclubSpace.s6)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                        BookclubSkeletonLine(type.headlineSmall)
                        BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6 * 2)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.Top) {
                    BookclubSkeletonCover(BookclubCoverMetric.mediumWidth)
                    Column(Modifier.weight(1f).height(BookclubSpace.homeClubMinHeight), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                        BookclubSkeletonLine(type.bodyMedium)
                        BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6 * 2)
                        Spacer(Modifier.weight(1f))
                        BookclubSkeletonLine(type.labelSmall)
                        Box(Modifier.fillMaxWidth().height(BookclubProgressBarMetric.trackHeight).background(BookclubThemeValues.colors.surfaceContainerHigh, RoundedCornerShape(BookclubRadius.pill)))
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeStats(
    entries: List<LibraryEntry>,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    RecompositionProbe("HomeStats")
    val onTheGo = entries.count(LibraryFilter.OnTheGo::matches)
    val want = entries.count(LibraryFilter.WantToRead::matches)
    val finished = entries.count(LibraryFilter.Finished::matches)
    val pages = entries.sumOf { it.currentPage.coerceAtLeast(0) }
    fun filterTile(filter: LibraryFilter, value: Int, label: String, tag: String) = BookclubStatTileSpec(
        value = value,
        label = label,
        testTag = tag,
        hint = copy.text("homeStatsOpensLibrary", language, parameters = mapOf("label" to label)),
        onClick = { openLibraryOnFilter(actions, filter) },
    )
    BookclubCard {
        BookclubStatStrip(
            listOf(
                filterTile(LibraryFilter.OnTheGo, onTheGo, copy.text("homeStatsReading", language), "home.stat.onTheGo"),
                filterTile(LibraryFilter.WantToRead, want, copy.text("homeStatsWantToRead", language), "home.stat.wantToRead"),
                filterTile(LibraryFilter.Finished, finished, copy.text("homeStatsFinished", language), "home.stat.finished"),
                BookclubStatTileSpec(
                    value = pages,
                    label = copy.text("homeStatsPages", language),
                    testTag = "home.stat.pages",
                    ink = BookclubThemeValues.colors.tertiary,
                ),
            ),
        )
    }
}

/** A Home stat tile opens the Library on the filter that produced its count, even when that is empty. */
internal fun openLibraryOnFilter(actions: BookclubActions, filter: LibraryFilter) {
    actions.selectLibraryFilter(filter)
    actions.selectTab(AppTab.Library)
}

@Composable
private fun HomeReadingCard(
    entry: LibraryEntry,
    copy: ProductCopy,
    language: ProductLanguage,
    errorMessage: String?,
    actions: BookclubActions,
) {
    val accent = BookclubThemeValues.accents.forKey(entry.book.title)
    val pressInteractionSource = remember { MutableInteractionSource() }
    BookclubCard(
        contentPadding = BookclubSpace.zero,
        contentSpacing = BookclubSpace.zero,
        pressInteractionSource = pressInteractionSource,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .bookclubPress(
                    role = Role.Button,
                    shape = RoundedCornerShape(
                        topStart = BookclubRadius.card,
                        topEnd = BookclubRadius.card,
                    ),
                    interactionSource = pressInteractionSource,
                    showIndication = false,
                ) { actions.openDetail(AppRoute.PersonalBook(entry.id)) }
                .padding(BookclubSpace.cardPaddingLg),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
            verticalAlignment = Alignment.Top,
        ) {
            BookclubCover(
                entry.book.title,
                entry.book.normalizedCoverUrl,
                width = BookclubCoverMetric.heroWidth,
            )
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
                .background(accent.fill.copy(alpha = BookclubThemeValues.colors.primaryTint16Opacity))
                .bookclubPress(
                    role = Role.Button,
                    shape = RoundedCornerShape(
                        bottomStart = BookclubRadius.card,
                        bottomEnd = BookclubRadius.card,
                    ),
                    interactionSource = pressInteractionSource,
                    showIndication = false,
                ) { actions.showSheet(ProductSheet.Page(entry.id)) }
                .padding(horizontal = BookclubSpace.cardPaddingLg, vertical = BookclubSpace.stackSm),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    copy.text(if (entry.currentRecord != null) "bookUpdatePrompt" else "bookStartPrompt", language),
                    style = BookclubThemeValues.type.headlineSmall,
                    color = accent.ink,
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
                text = entry.currentRecord?.let { "${(entry.fraction * 100).toInt()}%" },
                diameter = BookclubSpace.readingDial,
            )
        }
        errorMessage?.let {
            BookclubNotice(it, isError = true)
        }
    }
}

internal data class HomeClubProjection(
    val club: Club,
    val summary: ClubSummary?,
    val snapshot: ClubSnapshot?,
    val viewerReading: ClubReading?,
    val viewerBook: ClubBook?,
    val viewerPage: Int,
    val readerCount: Int,
)

internal enum class HomeClubCardContent {
    Closed,
    Reading,
    NoBook,
}

internal data class HomeClubCardPresentation(
    val content: HomeClubCardContent,
    val canReopen: Boolean,
)

internal fun canReopenClub(club: Club): Boolean {
    val viewer = club.viewerMembership
    return club.state == "closed" && viewer?.role == "owner" && viewer.state == "active" &&
        "reopen_club" in club.availableActions
}

internal fun homeClubCardPresentation(club: Club, hasBook: Boolean): HomeClubCardPresentation {
    if (club.state == "closed") {
        return HomeClubCardPresentation(
            content = HomeClubCardContent.Closed,
            canReopen = canReopenClub(club),
        )
    }
    return HomeClubCardPresentation(
        content = if (hasBook) HomeClubCardContent.Reading else HomeClubCardContent.NoBook,
        canReopen = false,
    )
}

private fun homeClubProjections(
    clubs: List<Club>,
    summaries: Map<String, ClubSummary>,
    snapshots: Map<String, ClubSnapshot>,
): List<HomeClubProjection> = clubs.map { club ->
    val summary = summaries[club.id]
    val snapshot = snapshots[club.id]
    val latestByMember = snapshot?.readings.orEmpty()
        .filter(ClubReading::isOpen)
        .groupBy(ClubReading::clubMembershipId)
        .mapValues { (_, rows) -> rows.maxByOrNull { it.startedAt.orEmpty() }!! }
    val snapshotViewerReading = club.viewerMembership?.id?.let(latestByMember::get)
    val viewerReading = snapshotViewerReading ?: summary?.viewerReading?.let { reading ->
        ClubReading(
            id = "summary:${club.id}:${reading.clubBookId}",
            clubMembershipId = club.viewerMembership?.id.orEmpty(),
            clubBookId = reading.clubBookId,
            trackedPages = reading.trackedPages,
            lifecycle = "active",
        )
    }
    val viewerBook = snapshotViewerReading?.let { reading ->
        snapshot?.books?.firstOrNull { it.id == reading.clubBookId }
    } ?: summary?.viewerReading?.let { reading ->
        ClubBook(
            id = reading.clubBookId,
            clubId = club.id,
            state = "available",
            book = reading.book,
        )
    }
    HomeClubProjection(
        club = club,
        summary = summary,
        snapshot = snapshot,
        viewerReading = viewerReading,
        viewerBook = viewerBook,
        viewerPage = viewerReading?.trackedPages ?: 0,
        readerCount = summary?.viewerReading?.readerCount?.coerceAtLeast(1)
            ?: viewerBook?.let { book -> latestByMember.values.count { it.clubBookId == book.id }.coerceAtLeast(1) }
            ?: 1,
    )
}

/** Keep the Club that is behind first, then preserve the loaded Club order. */
internal fun homeClubProjectionOrder(
    projections: List<HomeClubProjection>,
): List<HomeClubProjection> {
    val focus = projections.firstOrNull { projection ->
        projection.viewerReading != null &&
            projection.viewerBook?.let { book -> projection.viewerPage < book.book.pageCount } == true
    } ?: projections.firstOrNull()
    return focus?.let { selected -> listOf(selected) + projections.filter { it.club.id != selected.club.id } }
        .orEmpty()
}

@Composable
private fun HomeClubCard(
    projection: HomeClubProjection,
    copy: ProductCopy,
    language: ProductLanguage,
    onOpen: () -> Unit,
    onReopen: () -> Unit,
) {
    val memberCount = projection.summary?.memberCount
        ?: projection.snapshot?.memberships?.count { it.state == "active" }
        ?: 0
    val bookCount = projection.summary?.bookCount ?: projection.snapshot?.books?.size ?: 0
    val presentation = homeClubCardPresentation(projection.club, projection.viewerBook != null)
    val pressInteractionSource = remember { MutableInteractionSource() }
    BookclubCard(
        contentPadding = BookclubSpace.zero,
        contentSpacing = BookclubSpace.zero,
        pressInteractionSource = pressInteractionSource,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .bookclubPress(
                    role = Role.Button,
                    shape = RoundedCornerShape(
                        topStart = BookclubRadius.card,
                        topEnd = BookclubRadius.card,
                    ),
                    interactionSource = pressInteractionSource,
                    showIndication = false,
                    onClick = onOpen,
                )
                .padding(BookclubSpace.cardPaddingLg),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
            verticalAlignment = Alignment.Top,
        ) {
            val displayName = projection.club.displayName(copy, language)
            BookclubClubMark(displayName, projection.club.visibleImage)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                Text(displayName, style = BookclubThemeValues.type.headlineSmall)
                Text(
                    clubSummary(copy, language, memberCount, bookCount),
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
                projection.club.visibleDescription?.takeIf(String::isNotBlank)?.let {
                    Text(
                        it,
                        style = BookclubThemeValues.type.labelSmall,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.small),
                tint = BookclubThemeValues.colors.outline,
            )
        }

        when (presentation.content) {
            HomeClubCardContent.Closed -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = BookclubSpace.cardPaddingLg)
                    .padding(bottom = BookclubSpace.cardPaddingLg),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Outlined.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(BookclubIconSize.medium),
                        tint = BookclubThemeValues.colors.primary,
                    )
                    Text(
                        copy.text("homeClubClosed", language),
                        style = BookclubThemeValues.type.bodyMedium,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                }
                if (presentation.canReopen) {
                    BookclubButton(
                        label = copy.text("clubReopenAction", language),
                        onClick = onReopen,
                        variant = BookclubButtonVariant.Solid,
                        size = BookclubButtonSize.Medium,
                        fullWidth = false,
                        leadingIcon = Icons.Outlined.LockOpen,
                    )
                }
            }

            HomeClubCardContent.NoBook -> Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = BookclubSpace.minimumTouchTarget)
                    .bookclubPress(
                        role = Role.Button,
                        shape = RoundedCornerShape(
                            bottomStart = BookclubRadius.card,
                            bottomEnd = BookclubRadius.card,
                        ),
                        interactionSource = pressInteractionSource,
                        showIndication = false,
                        onClick = onOpen,
                    )
                    .padding(horizontal = BookclubSpace.cardPaddingLg)
                    .padding(bottom = BookclubSpace.cardPaddingLg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    copy.text(
                        clubNoBookCopyKey(bookCount),
                        language,
                    ),
                    modifier = Modifier.weight(1f),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }

            HomeClubCardContent.Reading -> projection.viewerBook?.let { clubBook ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bookclubPress(
                            role = Role.Button,
                            shape = RoundedCornerShape(
                                bottomStart = BookclubRadius.card,
                                bottomEnd = BookclubRadius.card,
                            ),
                            interactionSource = pressInteractionSource,
                            showIndication = false,
                            onClick = onOpen,
                        )
                        .padding(horizontal = BookclubSpace.cardPaddingLg)
                        .padding(bottom = BookclubSpace.cardPaddingLg),
                    horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
                    verticalAlignment = Alignment.Top,
                ) {
                    BookclubCover(
                        clubBook.book.title,
                        clubBook.book.normalizedCoverUrl,
                        width = BookclubCoverMetric.mediumWidth,
                    )
                    Column(
                        modifier = Modifier.weight(1f).heightIn(min = BookclubSpace.homeClubMinHeight),
                        verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
                    ) {
                        Text(clubBook.book.title, style = BookclubThemeValues.type.bodyMedium, maxLines = 2)
                        Text(
                            clubBook.book.authorLine,
                            style = BookclubThemeValues.type.labelSmall,
                            color = BookclubThemeValues.colors.onSurfaceVariant,
                            maxLines = 1,
                        )
                        Spacer(Modifier.weight(1f))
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
}

@Composable
fun LibraryScreen(state: BookclubUiState, copy: ProductCopy, actions: BookclubActions) {
    val library = state.product.library
    val language = state.language
    var query by remember { mutableStateOf(LibraryQuery()) }
    var isDateRangePickerPresented by remember { mutableStateOf(false) }
    val categoryOptions = remember(library.entries, language) {
        libraryCategoryOptions(library.entries, copy, language)
    }
    val years = remember(library.entries) {
        (library.entries.mapNotNull { it.selectedLibraryDate?.atZone(ZoneId.systemDefault())?.year } + LocalDate.now().year)
            .distinct()
            .sortedDescending()
    }
    val entries = libraryEntries(library.entries, library.filter, query)

    BookclubPage(
        flow = BookclubPageFlow.Page,
        backdrop = PageBackdrop.None,
        modifier = Modifier.testTag("tab.library.content"),
        isRefreshing = library.isLoading && !library.isInitialLoad,
        onRefresh = { actions.loadProduct(true) },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                copy.text("libraryTitle", language),
                modifier = Modifier.weight(1f),
                style = BookclubThemeValues.type.headlineLarge,
            )
            BookclubViewModeToggle(
                showsGrid = library.showsGrid,
                gridLabel = copy.text("libraryGridView", language),
                listLabel = copy.text("libraryListView", language),
                onGridSelected = { actions.setLibraryGrid(true) },
                onListSelected = { actions.setLibraryGrid(false) },
            )
        }

        when {
            library.libraryLoadFailed && library.entries.isEmpty() && !library.isInitialLoad -> BookclubEmptyState(
                title = copy.text("libraryLoadFailedTitle", language),
                body = copy.text("libraryLoadFailed", language),
                icon = Icons.AutoMirrored.Outlined.LibraryBooks,
                tone = BookclubEmptyStateTone.Neutral,
                action = copy.text("libraryRetry", language),
                onAction = { actions.loadProduct(true) },
            )
            library.entries.isEmpty() && library.isInitialLoad ->
                LibraryLoadingState(copy.text("libraryLoading", language), library.showsGrid)
            library.entries.isEmpty() -> BookclubEmptyState(
                title = copy.text("libraryEmptyTitle", language),
                body = copy.text("libraryEmptyBody", language),
                icon = Icons.AutoMirrored.Outlined.LibraryBooks,
                accent = BookclubThemeValues.accents.moss,
                action = copy.text("addFirstBook", language),
                onAction = { actions.selectTab(AppTab.Search) },
                illustration = R.drawable.library_empty,
            )
            else -> {
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
                    Box(Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
                        ) {
                            LibraryFilter.entries.forEach { filter ->
                                BookclubChip(
                                    label = libraryFilterLabel(copy, language, filter),
                                    selected = library.filter == filter,
                                    onClick = { actions.selectLibraryFilter(filter) },
                                    unselectedAccent = libraryFilterAccent(filter),
                                )
                            }
                            Spacer(Modifier.width(BookclubSpace.s2))
                        }
                    }
                    LibraryQueryControls(
                        query = query,
                        onQueryChange = { query = it },
                        categories = categoryOptions,
                        years = years,
                        copy = copy,
                        language = language,
                        isDateRangePickerPresented = isDateRangePickerPresented,
                        onDateRangePickerPresentedChange = { isDateRangePickerPresented = it },
                    )
                    if (entries.isEmpty()) {
                        if (query.hasContentFilters &&
                            libraryEntries(library.entries, library.filter, query.withoutContentFilters).isNotEmpty()
                        ) {
                            LibraryQueryEmpty(copy, language) {
                                query = query.withoutContentFilters
                            }
                        } else {
                            LibraryFilteredEmpty(library.filter, copy, language) { actions.selectTab(AppTab.Search) }
                        }
                    } else if (library.showsGrid) {
                        Column(verticalArrangement = Arrangement.spacedBy(BookclubLibraryCardMetric.gridGap)) {
                            entries.chunked(BookclubLibraryCardMetric.gridColumnCount).forEach { rowEntries ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(BookclubLibraryCardMetric.gridGap),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    rowEntries.forEach { entry ->
                                        LibraryTile(entry, copy, language, Modifier.weight(1f)) {
                                            actions.openDetail(AppRoute.PersonalBook(entry.id))
                                        }
                                    }
                                    repeat(BookclubLibraryCardMetric.gridColumnCount - rowEntries.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    } else {
                        BookclubCard(contentPadding = BookclubSpace.zero, contentSpacing = BookclubSpace.zero) {
                            entries.forEachIndexed { index, entry ->
                                LibraryListRow(entry, copy, language) {
                                    actions.openDetail(AppRoute.PersonalBook(entry.id))
                                }
                                if (index != entries.lastIndex) {
                                    Box(
                                        Modifier.fillMaxWidth().height(BookclubSpace.dividerHeight)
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
}

private enum class LibraryQueryMenu {
    Sort,
    Filter,
}

private enum class LibraryFilterMenuPage {
    Root,
    Genre,
    Date,
}

/**
 * iOS keeps one reset on the first level of its nested filter menu. Android keeps the same
 * first-level reset in the Filter control and closes the complete drill-in menu after applying it.
 */
@Composable
private fun LibraryClearFiltersItem(
    query: LibraryQuery,
    onQueryChange: (LibraryQuery) -> Unit,
    copy: ProductCopy,
    language: ProductLanguage,
    onDismissMenu: () -> Unit,
) {
    if (!query.hasContentFilters) return
    HorizontalDivider(color = BookclubThemeValues.colors.outlineVariant)
    DropdownMenuItem(
        text = { Text(copy.text("libraryQueryClearFilters", language)) },
        leadingIcon = {
            Icon(
                imageVector = Icons.Outlined.Replay,
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.medium),
            )
        },
        onClick = {
            onQueryChange(query.withoutContentFilters)
            onDismissMenu()
        },
    )
}

@Composable
private fun LibraryQueryOptionItem(
    title: String,
    selected: Boolean,
    selectedLabel: String,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = { Text(title) },
        leadingIcon = if (selected) {
            {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(BookclubIconSize.medium),
                )
            }
        } else {
            null
        },
        modifier = Modifier.semantics {
            if (selected) stateDescription = selectedLabel
        },
        onClick = onClick,
    )
}

@Composable
private fun LibraryFilterGroupItem(
    title: String,
    value: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                Text(title, style = BookclubThemeValues.type.labelBold)
                Text(
                    value,
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.medium),
            )
        },
        trailingIcon = {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.medium),
            )
        },
        onClick = onClick,
    )
}

@Composable
private fun LibraryFilterMenuHeader(title: String, onBack: () -> Unit) {
    DropdownMenuItem(
        text = { Text(title, style = BookclubThemeValues.type.labelBold) },
        leadingIcon = {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.medium),
            )
        },
        onClick = onBack,
    )
    HorizontalDivider(color = BookclubThemeValues.colors.outlineVariant)
}

@Composable
private fun LibraryUtilityControl(
    title: String,
    value: String,
    leadingIcon: ImageVector,
    isActive: Boolean,
    accessibilityTitle: String = title,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(BookclubRadius.small)
    Box(
        modifier = modifier
            .heightIn(min = BookclubSpace.minimumTouchTarget)
            .bookclubPress(
                onClickLabel = title,
                role = Role.Button,
                shape = shape,
                onClick = onClick,
            )
            .semantics {
                contentDescription = accessibilityTitle
                stateDescription = value
            },
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().heightIn(min = BookclubSpace.minimumTouchTarget),
            shape = shape,
            color = if (isActive) {
                BookclubThemeValues.colors.surfaceContainerHigh
            } else {
                BookclubThemeValues.colors.surfaceContainerLow
            },
            border = BorderStroke(BookclubRadius.hairline, BookclubThemeValues.colors.outlineVariant),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(
                    horizontal = BookclubSpace.s2,
                    vertical = BookclubSpace.s1,
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
            ) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(BookclubIconSize.medium),
                    tint = BookclubThemeValues.colors.onSurfaceVariant,
                )
                Text(
                    title,
                    modifier = Modifier.weight(1f),
                    style = BookclubThemeValues.type.labelBold,
                    color = BookclubThemeValues.colors.onSurface,
                )
                Icon(
                    imageVector = Icons.Outlined.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier.size(BookclubIconSize.small),
                    tint = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun LibraryQueryControls(
    query: LibraryQuery,
    onQueryChange: (LibraryQuery) -> Unit,
    categories: List<com.bookclub.app.core.product.LibraryCategoryOption>,
    years: List<Int>,
    copy: ProductCopy,
    language: ProductLanguage,
    isDateRangePickerPresented: Boolean,
    onDateRangePickerPresentedChange: (Boolean) -> Unit,
) {
    var openMenu by remember { mutableStateOf<LibraryQueryMenu?>(null) }
    var filterMenuPage by remember { mutableStateOf(LibraryFilterMenuPage.Root) }
    val filterCount = listOf(
        query.genre != com.bookclub.app.core.product.LibraryGenreFilter.All,
        query.date != com.bookclub.app.core.product.LibraryDateFilter.All,
    ).count { it }
    val stackControls = LocalDensity.current.fontScale >= BookclubLayout.accessibilityStackFontScale
    val sortTitle = copy.text("librarySortLabel", language)
    val filterTitle = if (filterCount == 0) {
        copy.text("libraryQueryFilterLabel", language)
    } else {
        copy.text(
            "libraryQueryFilterActive",
            language,
            parameters = mapOf("count" to filterCount.toString()),
        )
    }
    val sortValue = librarySortValue(query, copy, language)
    val genreValue = libraryGenreValue(query, categories, copy, language)
    val dateValue = libraryDateValue(query, copy, language)

    fun dismissMenu() {
        openMenu = null
        filterMenuPage = LibraryFilterMenuPage.Root
    }

    @Composable
    fun SortMenu() {
        DropdownMenu(
            expanded = openMenu == LibraryQueryMenu.Sort,
            onDismissRequest = ::dismissMenu,
        ) {
            LibraryQueryOptionItem(
                title = copy.text("librarySortLatestActivity", language),
                selected = query.sort == com.bookclub.app.core.product.LibrarySortOption.LatestActivity,
                selectedLabel = copy.text("selectedOption", language),
                onClick = {
                    onQueryChange(query.copy(sort = com.bookclub.app.core.product.LibrarySortOption.LatestActivity))
                    dismissMenu()
                },
            )
            LibraryQueryOptionItem(
                title = copy.text("librarySortDateAdded", language),
                selected = query.sort == com.bookclub.app.core.product.LibrarySortOption.DateAdded,
                selectedLabel = copy.text("selectedOption", language),
                onClick = {
                    onQueryChange(query.copy(sort = com.bookclub.app.core.product.LibrarySortOption.DateAdded))
                    dismissMenu()
                },
            )
            LibraryQueryOptionItem(
                title = copy.text("librarySortTitleAZ", language),
                selected = query.sort == com.bookclub.app.core.product.LibrarySortOption.TitleAz,
                selectedLabel = copy.text("selectedOption", language),
                onClick = {
                    onQueryChange(query.copy(sort = com.bookclub.app.core.product.LibrarySortOption.TitleAz))
                    dismissMenu()
                },
            )
            LibraryQueryOptionItem(
                title = copy.text("librarySortTitleZA", language),
                selected = query.sort == com.bookclub.app.core.product.LibrarySortOption.TitleZa,
                selectedLabel = copy.text("selectedOption", language),
                onClick = {
                    onQueryChange(query.copy(sort = com.bookclub.app.core.product.LibrarySortOption.TitleZa))
                    dismissMenu()
                },
            )
        }
    }

    @Composable
    fun FilterMenu() {
        DropdownMenu(
            expanded = openMenu == LibraryQueryMenu.Filter,
            onDismissRequest = ::dismissMenu,
        ) {
            when (filterMenuPage) {
                LibraryFilterMenuPage.Root -> {
                    LibraryFilterGroupItem(
                        title = copy.text("libraryGenreLabel", language),
                        value = genreValue,
                        icon = Icons.Outlined.AutoStories,
                        onClick = { filterMenuPage = LibraryFilterMenuPage.Genre },
                    )
                    LibraryFilterGroupItem(
                        title = copy.text("libraryDateLabel", language),
                        value = dateValue,
                        icon = Icons.Outlined.CalendarMonth,
                        onClick = { filterMenuPage = LibraryFilterMenuPage.Date },
                    )
                    LibraryClearFiltersItem(query, onQueryChange, copy, language, ::dismissMenu)
                }

                LibraryFilterMenuPage.Genre -> {
                    LibraryFilterMenuHeader(copy.text("libraryGenreLabel", language)) {
                        filterMenuPage = LibraryFilterMenuPage.Root
                    }
                    LibraryQueryOptionItem(
                        title = copy.text("libraryGenreAll", language),
                        selected = query.genre == com.bookclub.app.core.product.LibraryGenreFilter.All,
                        selectedLabel = copy.text("selectedOption", language),
                        onClick = {
                            onQueryChange(query.copy(genre = com.bookclub.app.core.product.LibraryGenreFilter.All))
                            dismissMenu()
                        },
                    )
                    LibraryQueryOptionItem(
                        title = copy.text("libraryGenreUnknown", language),
                        selected = query.genre == com.bookclub.app.core.product.LibraryGenreFilter.Unknown,
                        selectedLabel = copy.text("selectedOption", language),
                        onClick = {
                            onQueryChange(query.copy(genre = com.bookclub.app.core.product.LibraryGenreFilter.Unknown))
                            dismissMenu()
                        },
                    )
                    categories.forEach { category ->
                        LibraryQueryOptionItem(
                            title = category.label,
                            selected = query.genre == com.bookclub.app.core.product.LibraryGenreFilter.Category(category.key),
                            selectedLabel = copy.text("selectedOption", language),
                            onClick = {
                                onQueryChange(
                                    query.copy(
                                        genre = com.bookclub.app.core.product.LibraryGenreFilter.Category(category.key),
                                    ),
                                )
                                dismissMenu()
                            },
                        )
                    }
                }

                LibraryFilterMenuPage.Date -> {
                    LibraryFilterMenuHeader(copy.text("libraryDateLabel", language)) {
                        filterMenuPage = LibraryFilterMenuPage.Root
                    }
                    LibraryQueryOptionItem(
                        title = copy.text("libraryDateAll", language),
                        selected = query.date == com.bookclub.app.core.product.LibraryDateFilter.All,
                        selectedLabel = copy.text("selectedOption", language),
                        onClick = {
                            onQueryChange(query.copy(date = com.bookclub.app.core.product.LibraryDateFilter.All))
                            dismissMenu()
                        },
                    )
                    years.forEach { year ->
                        LibraryQueryOptionItem(
                            title = "${copy.text("libraryDateYear", language)} $year",
                            selected = query.date == com.bookclub.app.core.product.LibraryDateFilter.Year(year),
                            selectedLabel = copy.text("selectedOption", language),
                            onClick = {
                                onQueryChange(
                                    query.copy(date = com.bookclub.app.core.product.LibraryDateFilter.Year(year)),
                                )
                                dismissMenu()
                            },
                        )
                    }
                    LibraryQueryOptionItem(
                        title = copy.text("libraryDateCustom", language),
                        selected = query.date is com.bookclub.app.core.product.LibraryDateFilter.Custom,
                        selectedLabel = copy.text("selectedOption", language),
                        onClick = {
                            dismissMenu()
                            onDateRangePickerPresentedChange(true)
                        },
                    )
                }
            }
        }
    }

    if (stackControls) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
        ) {
            // Keep the popup anchor's measured geometry independent from its menu content. This
            // matters at accessibility font scales, where a collapsed DropdownMenu must not
            // collapse the utility surface around the label.
            Box(Modifier.fillMaxWidth().heightIn(min = BookclubSpace.minimumTouchTarget)) {
                LibraryUtilityControl(
                    title = sortTitle,
                    value = sortValue,
                    leadingIcon = Icons.Outlined.SwapVert,
                    isActive = query.sort != com.bookclub.app.core.product.LibrarySortOption.LatestActivity,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        filterMenuPage = LibraryFilterMenuPage.Root
                        openMenu = LibraryQueryMenu.Sort
                    },
                )
                if (openMenu == LibraryQueryMenu.Sort) SortMenu()
            }
            Box(Modifier.fillMaxWidth().heightIn(min = BookclubSpace.minimumTouchTarget)) {
                LibraryUtilityControl(
                    title = filterTitle,
                    value = "$genreValue, $dateValue",
                    leadingIcon = Icons.Outlined.Tune,
                    isActive = filterCount > 0,
                    accessibilityTitle = copy.text("libraryQueryFilterLabel", language),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        filterMenuPage = LibraryFilterMenuPage.Root
                        openMenu = LibraryQueryMenu.Filter
                    },
                )
                if (openMenu == LibraryQueryMenu.Filter) FilterMenu()
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
        ) {
            Box(Modifier.weight(1f).heightIn(min = BookclubSpace.minimumTouchTarget)) {
                LibraryUtilityControl(
                    title = sortTitle,
                    value = sortValue,
                    leadingIcon = Icons.Outlined.SwapVert,
                    isActive = query.sort != com.bookclub.app.core.product.LibrarySortOption.LatestActivity,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        filterMenuPage = LibraryFilterMenuPage.Root
                        openMenu = LibraryQueryMenu.Sort
                    },
                )
                if (openMenu == LibraryQueryMenu.Sort) SortMenu()
            }
            Box(Modifier.weight(1f).heightIn(min = BookclubSpace.minimumTouchTarget)) {
                LibraryUtilityControl(
                    title = filterTitle,
                    value = "$genreValue, $dateValue",
                    leadingIcon = Icons.Outlined.Tune,
                    isActive = filterCount > 0,
                    accessibilityTitle = copy.text("libraryQueryFilterLabel", language),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        filterMenuPage = LibraryFilterMenuPage.Root
                        openMenu = LibraryQueryMenu.Filter
                    },
                )
                if (openMenu == LibraryQueryMenu.Filter) FilterMenu()
            }
        }
    }

    if (isDateRangePickerPresented) {
        LibraryDateRangeDialog(
            query = query,
            copy = copy,
            language = language,
            onDismiss = { onDateRangePickerPresentedChange(false) },
            onApply = {
                onQueryChange(query.copy(date = it))
                onDateRangePickerPresentedChange(false)
            },
        )
    }
}

/** Genres sort in the reader's language, since that is the order the list is read in. */
private fun libraryCategoryOptions(
    entries: List<com.bookclub.app.core.product.LibraryEntry>,
    copy: ProductCopy,
    language: ProductLanguage,
): List<com.bookclub.app.core.product.LibraryCategoryOption> {
    val localizedLabel = { raw: String -> copy.libraryCategoryLabel(raw, language) }
    return entries
        .flatMap { it.categoryOptions(localizedLabel) }
        .groupBy(com.bookclub.app.core.product.LibraryCategoryOption::key)
        .mapNotNull { (key, values) -> values.minByOrNull(com.bookclub.app.core.product.LibraryCategoryOption::label)?.copy(key = key) }
        .sortedWith(
            compareBy<com.bookclub.app.core.product.LibraryCategoryOption>(
                { it.label.lowercase() },
                { it.key },
            ),
        )
}

private fun librarySortValue(query: LibraryQuery, copy: ProductCopy, language: ProductLanguage): String = when (query.sort) {
    com.bookclub.app.core.product.LibrarySortOption.LatestActivity -> copy.text("librarySortLatestActivity", language)
    com.bookclub.app.core.product.LibrarySortOption.DateAdded -> copy.text("librarySortDateAdded", language)
    com.bookclub.app.core.product.LibrarySortOption.TitleAz -> copy.text("librarySortTitleAZ", language)
    com.bookclub.app.core.product.LibrarySortOption.TitleZa -> copy.text("librarySortTitleZA", language)
}

private fun libraryGenreValue(
    query: LibraryQuery,
    categories: List<com.bookclub.app.core.product.LibraryCategoryOption>,
    copy: ProductCopy,
    language: ProductLanguage,
): String = when (val genre = query.genre) {
    com.bookclub.app.core.product.LibraryGenreFilter.All -> copy.text("libraryGenreAll", language)
    com.bookclub.app.core.product.LibraryGenreFilter.Unknown -> copy.text("libraryGenreUnknown", language)
    is com.bookclub.app.core.product.LibraryGenreFilter.Category -> categories.firstOrNull { it.key == genre.key }?.label
        ?: copy.text("libraryGenreAll", language)
}

private fun libraryDateValue(query: LibraryQuery, copy: ProductCopy, language: ProductLanguage): String = when (val date = query.date) {
    com.bookclub.app.core.product.LibraryDateFilter.All -> copy.text("libraryDateAll", language)
    is com.bookclub.app.core.product.LibraryDateFilter.Year -> "${copy.text("libraryDateYear", language)} ${date.year}"
    is com.bookclub.app.core.product.LibraryDateFilter.Custom -> copy.text("libraryDateCustom", language)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibraryDateRangeDialog(
    query: LibraryQuery,
    copy: ProductCopy,
    language: ProductLanguage,
    onDismiss: () -> Unit,
    onApply: (com.bookclub.app.core.product.LibraryDateFilter.Custom) -> Unit,
) {
    val existingRange = query.date as? com.bookclub.app.core.product.LibraryDateFilter.Custom
    val locale = if (language == ProductLanguage.PortugueseBR) Locale.forLanguageTag("pt-BR") else Locale.US
    val initialStart = existingRange?.start?.toUtcDayMillis()
    val initialEnd = existingRange?.end?.toUtcDayMillis()
    val pickerState = remember(locale, initialStart, initialEnd) {
        DateRangePickerState(
            locale = locale,
            initialSelectedStartDateMillis = initialStart,
            initialSelectedEndDateMillis = initialEnd,
        )
    }
    val start = pickerState.selectedStartDateMillis?.toLocalUtcDate()
    val end = pickerState.selectedEndDateMillis?.toLocalUtcDate()

    LocalizedPickerContext(language, locale) {
        DatePickerDialog(
            onDismissRequest = onDismiss,
            confirmButton = {
                TextButton(
                    enabled = start != null && end != null,
                    onClick = {
                        val selectedStart = start ?: return@TextButton
                        val selectedEnd = end ?: return@TextButton
                        onApply(
                            com.bookclub.app.core.product.LibraryDateFilter.Custom(selectedStart, selectedEnd),
                        )
                    },
                ) {
                    Text(copy.text("libraryDateApply", language))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text(copy.text("libraryCancel", language))
                }
            },
        ) {
            DateRangePicker(
                state = pickerState,
                title = { Text(copy.text("libraryDateCustom", language)) },
            )
        }
    }
}

/** Runs the Material pickers in the product language rather than the device language. */
@Composable
internal fun LocalizedPickerContext(language: ProductLanguage, locale: Locale, content: @Composable () -> Unit) {
    val baseConfiguration = LocalConfiguration.current
    val baseContext = LocalContext.current
    val localizedConfiguration = remember(language, baseConfiguration) {
        Configuration(baseConfiguration).apply {
            setLocales(LocaleList(locale))
        }
    }
    val localizedContext = baseContext.createConfigurationContext(localizedConfiguration)
    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedConfiguration,
        content = content,
    )
}

/**
 * A picked day is calendar components. Material stores it as that day's UTC midnight, so it round-trips
 * through UTC only to carry the components; the user's timezone decides which day "today" is.
 */
internal fun LocalDate.toUtcDayMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

internal fun Long.toLocalUtcDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

/** Single-day picker whose selectable range ends today in the user's timezone. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PastDatePickerDialog(
    initial: LocalDate,
    copy: ProductCopy,
    language: ProductLanguage,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit,
) {
    val locale = if (language == ProductLanguage.PortugueseBR) Locale.forLanguageTag("pt-BR") else Locale.US
    val todayMillis = LocalDate.now().toUtcDayMillis()
    val pickerState = remember(locale, initial) {
        DatePickerState(
            locale = locale,
            initialSelectedDateMillis = initial.toUtcDayMillis(),
            yearRange = 1900..LocalDate.now().year,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= todayMillis
                override fun isSelectableYear(year: Int) = year <= LocalDate.now().year
            },
        )
    }
    val selected = pickerState.selectedDateMillis?.toLocalUtcDate()
    LocalizedPickerContext(language, locale) {
        DatePickerDialog(
            onDismissRequest = onDismiss,
            confirmButton = {
                TextButton(enabled = selected != null, onClick = { selected?.let(onConfirm) }) {
                    Text(copy.text("libraryDateApply", language))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text(copy.text("libraryCancel", language)) }
            },
        ) {
            DatePicker(state = pickerState, showModeToggle = false)
        }
    }
}

@Composable
internal fun LibraryLoadingState(label: String, showsGrid: Boolean = true) {
    val type = BookclubThemeValues.type
    Column(
        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            repeat(3) {
                Box(Modifier.weight(1f).height(BookclubSpace.minimumTouchTarget).background(BookclubThemeValues.colors.surfaceContainerHigh, RoundedCornerShape(BookclubRadius.pill)))
            }
        }
        if (showsGrid) {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubLibraryCardMetric.gridGap)) {
                repeat(2) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BookclubLibraryCardMetric.gridGap), verticalAlignment = Alignment.Top) {
                        repeat(BookclubLibraryCardMetric.gridColumnCount) {
                            Column(
                                Modifier.weight(1f).background(BookclubThemeValues.colors.surfaceContainerLowest, RoundedCornerShape(BookclubRadius.card)).padding(BookclubLibraryCardMetric.cardInset),
                                verticalArrangement = Arrangement.spacedBy(BookclubLibraryCardMetric.contentGap),
                            ) {
                                Box(Modifier.fillMaxWidth().padding(horizontal = BookclubLibraryCardMetric.coverInlineInset).aspectRatio(BookclubCoverMetric.widthToHeightRatio).background(BookclubThemeValues.colors.surfaceContainerHigh, RoundedCornerShape(BookclubRadius.cover)))
                                LibraryMetadataSlot(
                                    title = {
                                        Column {
                                            repeat(BookclubLibraryCardMetric.titleLineCount) {
                                                BookclubSkeletonLine(type.labelBold)
                                            }
                                        }
                                    },
                                    author = {
                                        BookclubSkeletonLine(
                                            type.labelSmall,
                                            width = BookclubSpace.s6 * 2,
                                        )
                                    },
                                )
                                LibraryStatusSlot {
                                    BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            BookclubCard(contentPadding = BookclubSpace.zero, contentSpacing = BookclubSpace.zero) {
                repeat(4) { index ->
                    Row(
                        Modifier.padding(horizontal = BookclubSpace.cardPaddingLg, vertical = BookclubSpace.stackSm),
                        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BookclubSkeletonCover()
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                            BookclubSkeletonLine(type.bodyMedium)
                            BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6 * 2)
                            BookclubSkeletonLine(type.labelSmall, width = BookclubLibraryCardMetric.compactStatusMaxWidth)
                        }
                        BookclubSkeletonLine(type.labelSmall, width = BookclubIconSize.small)
                    }
                    if (index < 3) BookclubDivider()
                }
            }
        }
    }
}

private fun libraryEntries(
    entries: List<LibraryEntry>,
    filter: LibraryFilter,
    query: LibraryQuery = LibraryQuery(),
): List<LibraryEntry> = query.applyTo(entries, filter)

private fun libraryFilterLabel(copy: ProductCopy, language: ProductLanguage, filter: LibraryFilter): String = copy.text(
    when (filter) {
        LibraryFilter.Reading -> "libraryFilterReading"
        LibraryFilter.Paused -> "libraryFilterPaused"
        LibraryFilter.OnTheGo -> "libraryFilterOnTheGo"
        LibraryFilter.WantToRead -> "libraryFilterWantToRead"
        LibraryFilter.Finished -> "libraryFilterFinished"
        LibraryFilter.All -> "libraryFilterAll"
    },
    language,
)

/** Status chips use stable filter keys, never localized labels, for accent choice. */
@Composable
private fun libraryFilterAccent(filter: LibraryFilter): BookclubAccent =
    BookclubThemeValues.accents.forKey(
        when (filter) {
            LibraryFilter.Reading -> "reading"
            LibraryFilter.Paused -> "paused"
            LibraryFilter.OnTheGo -> "on_the_go"
            LibraryFilter.WantToRead -> "want_to_read"
            LibraryFilter.Finished -> "finished"
            LibraryFilter.All -> "all"
        },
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
        LibraryFilter.OnTheGo -> "libraryOnTheGoEmptyTitle"
        LibraryFilter.WantToRead -> "libraryWantToReadEmptyTitle"
        LibraryFilter.Finished -> "libraryFinishedEmptyTitle"
        LibraryFilter.All -> "libraryEmptyTitle"
    }
    BookclubEmptyState(
        title = copy.text(titleKey, language),
        body = copy.text("libraryFilterEmptyBody", language),
        icon = Icons.AutoMirrored.Outlined.LibraryBooks,
        action = copy.text("libraryFilterSearchAction", language),
        onAction = onSearch,
    )
}

@Composable
private fun LibraryQueryEmpty(
    copy: ProductCopy,
    language: ProductLanguage,
    onClearFilters: () -> Unit,
) {
    BookclubEmptyState(
        title = copy.text("libraryQueryEmptyTitle", language),
        body = copy.text("libraryQueryEmptyBody", language),
        icon = Icons.Outlined.Clear,
        action = copy.text("libraryQueryClearFilters", language),
        onAction = onClearFilters,
    )
}

@Composable
private fun LibraryTile(
    entry: LibraryEntry,
    copy: ProductCopy,
    language: ProductLanguage,
    modifier: Modifier,
    onOpen: () -> Unit,
) {
    val shape = RoundedCornerShape(BookclubRadius.card)
    val restingShadow = BookclubShadows.level1()
    Surface(
        modifier = modifier.bookclubPress(
            role = Role.Button,
            shape = shape,
            restingShadow = restingShadow,
            onClick = onOpen,
        ),
        shape = shape,
        color = BookclubThemeValues.colors.surfaceContainerLowest,
        shadowElevation = BookclubSpace.zero,
    ) {
        Column(
            Modifier.padding(BookclubLibraryCardMetric.cardInset),
            verticalArrangement = Arrangement.spacedBy(BookclubLibraryCardMetric.contentGap),
        ) {
            BookclubCover(
                entry.book.title,
                entry.book.normalizedCoverUrl,
                modifier = Modifier.padding(horizontal = BookclubLibraryCardMetric.coverInlineInset),
                // iOS lets the grid column stretch the .md cover while keeping the
                // .md fallback type role. `fillsWidth` owns the slot explicitly;
                // intrinsic bitmap dimensions never participate in measurement.
                width = BookclubCoverMetric.mediumWidth,
                fillsWidth = true,
            )
            LibraryMetadataSlot(
                title = {
                    Text(
                        entry.book.title,
                        style = BookclubThemeValues.type.labelBold,
                        maxLines = BookclubLibraryCardMetric.titleLineCount,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                author = {
                    Text(
                        entry.book.authorLine,
                        style = BookclubThemeValues.type.labelSmall,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                        maxLines = BookclubLibraryCardMetric.authorLineCount,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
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
        modifier = Modifier.fillMaxWidth().bookclubPress(role = Role.Button, onClick = onOpen)
            .padding(horizontal = BookclubSpace.cardPaddingLg, vertical = BookclubSpace.stackSm),
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BookclubCover(
            entry.book.title,
            entry.book.normalizedCoverUrl,
            width = BookclubCoverMetric.smallWidth,
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            Text(entry.book.title, style = BookclubThemeValues.type.bodyMedium, maxLines = 2)
            Text(
                entry.book.authorLine,
                style = BookclubThemeValues.type.labelSmall,
                color = BookclubThemeValues.colors.onSurfaceVariant,
                maxLines = 1,
            )
            LibraryStatus(entry, copy, language, compact = true)
        }
        Icon(
            Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            modifier = Modifier.size(BookclubIconSize.small),
            tint = BookclubThemeValues.colors.outline,
        )
    }
}

@Composable
private fun LibraryStatus(
    entry: LibraryEntry,
    copy: ProductCopy,
    language: ProductLanguage,
    compact: Boolean = false,
) {
    LibraryStatusSlot(compact = compact) {
        when {
            // A list row is read left to right, so its status has to hold its own line beside
            // a small cover. The two word states take the Badge — the one status mark this
            // system has — and a reading book keeps the measurable mint track, because a
            // fraction is a value and a badge cannot carry one. Tiles keep the inline mark
            // instead: their footer is a fixed single line so a grid of covers stays aligned.
            entry.isFinished -> if (compact) {
                BookclubStatusBadge(
                    label = copy.text("libraryFinishedBadge", language),
                    tone = BookclubStatusBadgeTone.Progress,
                    leadingIcon = Icons.Outlined.CheckCircle,
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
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
                        maxLines = 1,
                    )
                }
            }
            entry.currentRecord != null -> BookclubProgressBar(
                entry.fraction,
                if (compact) {
                    Modifier.widthIn(max = BookclubLibraryCardMetric.compactStatusMaxWidth).fillMaxWidth()
                } else {
                    Modifier.fillMaxWidth()
                },
            )
            compact -> BookclubStatusBadge(label = copy.text("bookStatusWantToRead", language))
            else -> Text(
                copy.text("bookStatusWantToRead", language),
                style = BookclubThemeValues.type.labelSmall,
                color = BookclubThemeValues.colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

/** Exact token line boxes keep every card row aligned regardless of rendered glyph count. */
@Composable
private fun LibraryMetadataSlot(
    title: @Composable () -> Unit,
    author: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val titleHeight = with(density) {
        BookclubThemeValues.type.labelBold.lineHeight.toDp()
    } * BookclubLibraryCardMetric.titleLineCount
    val authorHeight = with(density) {
        BookclubThemeValues.type.labelSmall.lineHeight.toDp()
    } * BookclubLibraryCardMetric.authorLineCount

    Column(verticalArrangement = Arrangement.spacedBy(BookclubLibraryCardMetric.metadataGap)) {
        Box(
            modifier = Modifier.fillMaxWidth().height(titleHeight),
            contentAlignment = Alignment.TopStart,
        ) {
            title()
        }
        Box(
            modifier = Modifier.fillMaxWidth().height(authorHeight),
            contentAlignment = Alignment.TopStart,
        ) {
            author()
        }
    }
}

/** One resolved height for every status branch at the current Android font scale. */
@Composable
private fun LibraryStatusSlot(
    compact: Boolean = false,
    content: @Composable () -> Unit,
) {
    val labelLineHeight = with(LocalDensity.current) {
        BookclubThemeValues.type.labelSmall.lineHeight.toDp()
    }
    Box(
        modifier = Modifier
            .then(
                if (compact) {
                    Modifier.heightIn(min = maxOf(BookclubLibraryCardMetric.footerBaseHeight, labelLineHeight))
                } else {
                    Modifier.height(maxOf(BookclubLibraryCardMetric.footerBaseHeight, labelLineHeight))
                },
            )
            .fillMaxWidth(),
        contentAlignment = Alignment.CenterStart,
    ) {
        content()
    }
}

@Composable
fun SearchScreen(state: BookclubUiState, copy: ProductCopy, actions: BookclubActions) {
    val language = state.language
    val search = state.product.search
    BookclubPage(
        flow = BookclubPageFlow.Page,
        backdrop = PageBackdrop.None,
        modifier = Modifier.testTag("tab.search.content"),
    ) {
        Text(copy.text("searchTitle", language), style = BookclubThemeValues.type.headlineLarge)
        BookclubSearchField(
            placeholder = copy.text("searchPlaceholder", language),
            value = search.term,
            onValueChange = actions.updateSearchTerm,
            clearLabel = copy.text("searchClear", language),
            onSubmit = actions.submitSearch,
            modifier = Modifier.testTag("search.field"),
        )
        search.addErrorMessage?.let { BookclubNotice(it, true) }

        when {
            search.errorMessage != null && search.results.isEmpty() -> BookclubNotice(search.errorMessage, true)
            search.isSearching && search.results.isEmpty() ->
                SearchLoadingState(copy.text("searchLoading", language))
            search.results.isNotEmpty() -> {
                search.errorMessage?.let { BookclubNotice(it, true) }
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
                        size = BookclubButtonSize.Medium,
                    )
                }
            }
            search.submittedTerm.isEmpty() -> BookclubEmptyState(
                // intentionally no CTA: typing in the search field above is the resolving action.
                title = copy.text("searchIdleTitle", language),
                body = copy.text("searchIdleBody", language),
                icon = Icons.Outlined.Search,
                accent = BookclubThemeValues.accents.amber,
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
internal fun SearchLoadingState(label: String) {
    BookclubSearchLoadingRows(label)
}

@Composable
fun AuthorBooksSheet(
    sheet: ProductSheet.AuthorBooks,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val search = state.product.search.authorBooks
    val results = search.results.filter { it.matchesAuthor(sheet.author) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(BookclubSpace.containerMargin),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        ) {
            Text(
                copy.text(
                    "searchAuthorBooksTitle",
                    language,
                    parameters = mapOf("author" to sheet.author),
                ),
                modifier = Modifier.weight(1f),
                style = BookclubThemeValues.type.headlineLarge,
            )
            BookclubButton(
                copy.text("closeAction", language),
                actions.dismissSheet,
                variant = BookclubButtonVariant.Text,
                size = BookclubButtonSize.Medium,
                fullWidth = false,
            )
        }

        state.product.search.addErrorMessage?.let { BookclubNotice(it, true) }

        when {
            search.errorMessage != null && search.results.isEmpty() ->
                BookclubNotice(search.errorMessage, true)
            search.isSearching -> SearchLoadingState(copy.text("searchLoading", language))
            results.isNotEmpty() -> Column(
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)
            ) {
                results.forEach { item -> SearchResultCard(item, state, copy, actions) }
            }
            else -> Text(
                copy.text(
                    "searchNoResults",
                    language,
                    parameters = mapOf("term" to sheet.author),
                ),
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        }

        when {
            search.isLoadingMore -> Box(
                Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = BookclubThemeValues.colors.primary)
            }
            search.hasNextPage -> BookclubButton(
                copy.text("searchLoadMore", language),
                actions.loadMoreAuthorBooks,
                variant = BookclubButtonVariant.Ghost,
                size = BookclubButtonSize.Medium,
            )
        }

        Spacer(Modifier.height(BookclubSpace.s2))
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
    BookclubCard(contentPadding = BookclubSpace.cardPadding) {
        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.Top) {
            BookclubCover(
                item.title,
                item.normalizedCoverUrl,
                width = BookclubCoverMetric.smallWidth,
                onClick = { actions.openSearchDetail(item.id) },
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(
                        Modifier.weight(1f).bookclubPress(role = Role.Button) { actions.openSearchDetail(item.id) },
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
                            item.averageRatingValue?.let { BookclubRatingBadge(it) }
                        }
                    }
                    // The button is taller than one title line; pull it up so its centre sits on the title line.
                    val titleLine = with(LocalDensity.current) { BookclubThemeValues.type.headlineSmall.lineHeight.toDp() }
                    BookclubIconButton(
                        icon = Icons.Outlined.Info,
                        contentDescription = copy.text("searchDetailsAction", language),
                        onClick = { actions.openSearchDetail(item.id) },
                        modifier = Modifier.offset(y = (titleLine - BookclubSpace.minimumTouchTarget) / 2),
                        tint = BookclubThemeValues.colors.primary,
                    )
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Weighted without fill: the Add action is measured first so a wide rating or a large font scale can never squeeze it out.
                    item.communityRating?.let {
                        BookclubCommunityRating(it, copy, language, Modifier.weight(1f, fill = false))
                    } ?: Spacer(Modifier.weight(1f, fill = false))
                    Spacer(Modifier.width(BookclubSpace.s1))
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
            Icon(
                Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = BookclubThemeValues.colors.primary,
                modifier = Modifier.size(BookclubIconSize.extraSmall),
            )
            Spacer(Modifier.width(BookclubSpace.micro))
            Text(copy.text("searchAdded", language), style = BookclubThemeValues.type.labelBold, color = BookclubThemeValues.colors.primary)
        }
        adding -> CircularProgressIndicator(Modifier.size(BookclubIconSize.extraLarge), color = BookclubThemeValues.colors.primary)
        item.isAddable -> BookclubButton(
            label = copy.text("searchAddAction", language),
            onClick = { actions.addSearchBook(item.id) },
            modifier = Modifier.testTag("search.add.${item.id}"),
            enabled = !addingAny,
            variant = BookclubButtonVariant.Tonal,
            size = BookclubButtonSize.Small,
            fullWidth = false,
        )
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
    val search = state.product.search
    val item = search.results.firstOrNull { it.id == searchBookId }
        ?: search.authorBooks.results.firstOrNull { it.id == searchBookId }
    val language = state.language
    if (item == null) {
        BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None) {
            BookclubBackHeader(copy.text("backAction", language), actions.closeDetail)
            BookclubNotice(copy.text("searchFailed", language), true)
        }
        return
    }
    BookDetailsContent(item, state, copy, actions)
}

/** The library's "View more details": the same details page, opened from a book the reader owns. */
@Composable
fun LibraryBookDetailScreen(
    userBookId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val entry = state.product.library.entries.firstOrNull { it.id == userBookId }
    if (entry == null) {
        BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None) {
            BookclubBackHeader(copy.text("backAction", state.language), actions.closeDetail)
            BookclubNotice(copy.text("searchFailed", state.language), true)
        }
        return
    }
    val book = entry.book
    BookDetailsContent(
        SearchBook(
            bookId = book.id,
            source = book.source,
            externalId = book.externalId,
            title = book.title,
            subtitle = book.subtitle,
            authors = book.authors,
            pageCount = book.pageCount.takeIf { it > 0 },
            publisher = book.publisher,
            coverImageUrl = book.coverImageUrl,
            averageRating = book.averageRating,
            ratingsCount = book.ratingsCount,
            description = book.description,
            publishedDate = book.publishedDate,
            mainCategory = book.mainCategory,
            categories = book.categories,
            language = book.language,
            isbn10 = book.isbn10,
            isbn13 = book.isbn13,
            communityRating = book.communityRating,
            existsLocally = true,
        ),
        state,
        copy,
        actions,
    )
}

@Composable
private fun BookDetailsContent(
    item: SearchBook,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    BookclubPage(
        flow = BookclubPageFlow.Form,
        backdrop = PageBackdrop.None,
    ) {
        BookDetailsBody(item, state, copy, actions, readOnly = false, onBack = actions.closeDetail)
    }
}

/**
 * The shared details body. [readOnly] hides every path to an add action (the Add button and author
 * results), which is how the club picker shows a book without leaving its own add flow.
 */
@Composable
internal fun ColumnScope.BookDetailsBody(
    item: SearchBook,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
    readOnly: Boolean,
    onBack: () -> Unit,
) {
    val language = state.language
    val owned = isOwned(item, state.product.library.entries) || item.id in state.product.search.addedIds
    val adding = state.product.search.addingId == item.id
    run {
        BookclubBackHeader(copy.text("backAction", language), onBack)
        Text(copy.text("searchDetailsTitle", language), style = BookclubThemeValues.type.labelBold, color = BookclubThemeValues.colors.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.Top) {
            BookclubCover(
                item.title,
                item.normalizedCoverUrl,
                width = BookclubCoverMetric.largeWidth,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                Text(item.title, style = BookclubThemeValues.type.headlineLarge)
                item.subtitle?.takeIf(String::isNotBlank)?.let {
                    Text(it, style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
                }
                if (item.authors.isEmpty() || readOnly) {
                    Text(
                        item.authorLine,
                        style = BookclubThemeValues.type.labelBold,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                } else {
                    item.authors.forEach { author ->
                        Text(
                            author,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = BookclubSpace.minimumTouchTarget)
                                .bookclubPress(role = Role.Button) {
                                    actions.openAuthorBooks(author)
                                }
                                .padding(vertical = BookclubSpace.s1)
                                .semantics {
                                    contentDescription = copy.text(
                                        "searchAuthorAction",
                                        language,
                                        parameters = mapOf("author" to author),
                                    )
                                },
                            style = BookclubThemeValues.type.labelBold,
                            color = BookclubThemeValues.colors.primary,
                        )
                    }
                }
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
            DetailLine(copy.text("searchCategoryLabel", language), copy.libraryCategoryLabel(it, language))
        }
        if (item.categories.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
            ) {
                item.categories.forEach { category ->
                    BookclubStatusBadge(copy.libraryCategoryLabel(category, language))
                }
            }
        }
        item.averageRatingValue?.let { rating ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                BookclubRatingBadge(rating)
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
        item.communityRating?.let { BookclubCommunityRating(it, copy, language) }
        if (!readOnly) {
            BookclubButton(
                label = when {
                    owned -> copy.text("searchAdded", language)
                    adding -> copy.text("searchAdding", language)
                    else -> copy.text("searchDetailAddAction", language)
                },
                onClick = { actions.addSearchBook(item.id) },
                enabled = !owned && !adding && state.product.search.addingId == null && item.isAddable,
                isLoading = adding,
            )
        }
        // Only a row the API already stores has a book id to ask about.
        if (item.existsLocally == true && item.bookId != null) {
            CommunityNotesSection(item.bookId, state, copy, actions, allowsReport = !readOnly)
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

private fun isOwned(item: SearchBook, entries: List<LibraryEntry>): Boolean = entries.any { entry ->
    item.source == entry.book.source &&
        (item.bookId?.let { it == entry.book.id } == true ||
            (!item.externalId.isNullOrBlank() && item.externalId == entry.book.externalId))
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
