package com.bookclub.app.feature.home.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.bookclub.app.ui.theme.BookclubSpace
import kotlinx.coroutines.flow.collectLatest

/** `key` supplies the identity constraint carried by Swift's Identifiable generic parameter. */
@Composable
internal fun <Item> HomeCarouselPager(items: List<Item>, selectedID: MutableState<String?>, key: (Item) -> String, card: @Composable (Item) -> Unit) {
    val ids = items.map(key)
    val pagerState = rememberPagerState(initialPage = ids.indexOf(selectedID.value).coerceAtLeast(0), pageCount = { items.size })
    LaunchedEffect(ids, selectedID.value) {
        val index = ids.indexOf(selectedID.value).takeIf { it >= 0 } ?: 0
        if (items.isNotEmpty() && index != pagerState.currentPage) pagerState.scrollToPage(index)
    }
    LaunchedEffect(pagerState, ids) {
        snapshotFlow { pagerState.currentPage }.collectLatest { index -> items.getOrNull(index)?.let { selectedID.value = key(it) } }
    }
    HorizontalPager(state = pagerState, beyondViewportPageCount = 0, modifier = Modifier.fillMaxWidth(),
        pageSpacing = BookclubSpace.zero, verticalAlignment = Alignment.Top, key = { index -> key(items[index]) }) { index ->
        Box(Modifier.fillMaxWidth().padding(horizontal = BookclubSpace.gutter).then(
            if (key(items[index]) != selectedID.value) Modifier.clearAndSetSemantics {} else Modifier)) { card(items[index]) }
    }
}

internal fun reconcileHomeSelection(ids: List<String>, selectedID: String?): String? = selectedID?.takeIf(ids::contains) ?: ids.firstOrNull()
