package com.bookclub.app.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.AppTab
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.RecompositionProbe
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.components.BookclubEmptyStateSideArt
import com.bookclub.app.ui.theme.BookclubEmphasis
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import kotlinx.coroutines.flow.collectLatest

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
internal fun HomeReadingCarousel(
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
internal fun HomeClubCarousel(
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
