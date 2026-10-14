package com.bookclub.app.feature.home

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.app.AppTab
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.ui.RecompositionProbe
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.components.BookclubEmptyStateSideArt
import com.bookclub.app.ui.theme.BookclubSpace
import kotlinx.coroutines.flow.collectLatest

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

    HomeCarouselHeader(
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
        ReadingCard(
            entry = entry,
            copy = copy,
            language = language,
            errorMessage = operationErrors[entry.id],
            actions = actions,
        )
    } else {
        HomeCarouselPager(
            items = entries,
            pagerState = pagerState,
            key = { entry -> entry.id },
        ) { entry ->
            ReadingCard(
                entry = entry,
                copy = copy,
                language = language,
                errorMessage = operationErrors[entry.id],
                actions = actions,
            )
        }
    }
}
