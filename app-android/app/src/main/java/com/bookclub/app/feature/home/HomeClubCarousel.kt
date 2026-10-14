package com.bookclub.app.feature.home

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.ui.RecompositionProbe
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.components.BookclubEmptyStateSideArt
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import kotlinx.coroutines.flow.collectLatest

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

    HomeCarouselHeader(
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
        ClubPaceCard(
            projection = projection,
            copy = copy,
            language = language,
            onOpen = { actions.openDetail(AppRoute.Club(projection.club.id)) },
            onReopen = {
                actions.showSheet(ProductSheet.ClubLifecycle(projection.club.id, "reopen"))
            },
        )
    } else {
        HomeCarouselPager(
            items = projections,
            pagerState = pagerState,
            key = { projection -> projection.club.id },
        ) { projection ->
            ClubPaceCard(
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
