package com.bookclub.app.feature.home

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.ui.theme.BookclubSpace

@Composable
internal fun <T> HomeCarouselPager(
    items: List<T>,
    pagerState: PagerState,
    key: (T) -> String,
    content: @Composable (T) -> Unit,
) {
    HorizontalPager(
        state = pagerState,
        beyondViewportPageCount = 0,
        modifier = Modifier.fillMaxWidth(),
        // Inset each page and gap them apart so the card's elevation shadow blurs
        // into the gutter instead of being clipped square at the page boundary or
        // covered by the next card's edge.
        contentPadding = PaddingValues(horizontal = BookclubSpace.gutter),
        pageSpacing = BookclubSpace.gutter * 2,
        verticalAlignment = Alignment.Top,
        key = { page -> key(items[page]) },
    ) { page -> content(items[page]) }
}

internal fun reconcileHomeSelection(ids: List<String>, selectedID: String?): String? =
    selectedID?.takeIf(ids::contains) ?: ids.firstOrNull()
