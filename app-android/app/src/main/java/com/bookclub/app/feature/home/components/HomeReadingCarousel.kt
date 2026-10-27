package com.bookclub.app.feature.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.runtime.*
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.library.store.LibraryStore
import com.bookclub.app.ui.rememberBookclubRouteState
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

@Composable
internal fun HomeReadingCarousel(readings: List<LibraryBook>, store: LibraryStore, copy: BookclubCopy,
    namespace: BookclubZoomScope? = null,
    onNavigateToSearch: () -> Unit, onOpenBook: (String) -> Unit, onFinish: (BookclubCompletionStats) -> Unit,
) {
    val selectedID = rememberBookclubRouteState("home-reading-selection") { mutableStateOf<String?>(null) }
    val ids = readings.map { it.id }
    val selectedIndex = ids.indexOf(selectedID.value).takeIf { it >= 0 } ?: 0
    LaunchedEffect(ids) { selectedID.value = reconcileHomeSelection(ids, selectedID.value) }
    val adjust: ((AccessibilityAdjustmentDirection) -> Unit)? = if (ids.size <= 1) null else { direction ->
        val target = if (direction == AccessibilityAdjustmentDirection.Increment) (selectedIndex + 1).coerceAtMost(ids.lastIndex) else (selectedIndex - 1).coerceAtLeast(0)
        selectedID.value = ids[target]
    }
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        HomeCarouselHeader(copy.text("homeReadingSection"), readings.size,
            selectedIndex.takeIf { ids.size > 1 }, ids.size.takeIf { it > 1 },
            ids.size.takeIf { it > 1 }?.let { homeSectionCounterAccessibility(copy, selectedIndex, it) }, adjust)
        if (readings.isEmpty()) BookclubEmptyState(copy.text("homeNoReadingTitle"), copy.text("homeNoReadingBody"), Icons.Outlined.AutoStories,
            accent = BookclubThemeValues.accents.cobalt, action = copy.text("addFirstBook"), onAction = onNavigateToSearch, sideArt = BookclubEmptyStateSideArt.Reading)
        else if (readings.size == 1) { val item = readings.single(); ReadingCard(item, store, copy, namespace, { onOpenBook(item.id) }, onFinish) }
        else HomeCarouselPager(readings, selectedID, key = { it.id }) { item -> ReadingCard(item, store, copy, namespace, { onOpenBook(item.id) }, onFinish) }
    }
}
