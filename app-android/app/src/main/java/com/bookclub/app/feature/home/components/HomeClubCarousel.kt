package com.bookclub.app.feature.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.runtime.*
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.library.store.LibraryStore
import com.bookclub.app.ui.rememberBookclubRouteState
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

@Composable
internal fun HomeClubCarousel(clubs: List<com.bookclub.app.feature.clubs.models.ClubSummary>, copy: BookclubCopy,
    onNavigateToCreate: () -> Unit, onOpenClub: (String) -> Unit, onRequestReopen: (com.bookclub.app.feature.clubs.models.ClubSummary) -> Unit,
) {
    val selectedID = rememberBookclubRouteState("home-club-selection") { mutableStateOf<String?>(null) }
    val ids = clubs.map { it.id }
    val selectedIndex = ids.indexOf(selectedID.value).takeIf { it >= 0 } ?: 0
    LaunchedEffect(ids) { selectedID.value = reconcileHomeSelection(ids, selectedID.value) }
    val adjust: ((AccessibilityAdjustmentDirection) -> Unit)? = if (ids.size <= 1) null else { direction ->
        val target = if (direction == AccessibilityAdjustmentDirection.Increment) (selectedIndex + 1).coerceAtMost(ids.lastIndex) else (selectedIndex - 1).coerceAtLeast(0)
        selectedID.value = ids[target]
    }
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        HomeCarouselHeader(copy.text("homeClubSection"), clubs.size,
            selectedIndex.takeIf { ids.size > 1 }, ids.size.takeIf { it > 1 },
            ids.size.takeIf { it > 1 }?.let { homeSectionCounterAccessibility(copy, selectedIndex, it) }, adjust)
        if (clubs.isEmpty()) BookclubEmptyState(copy.text("noClubsTitle"), copy.text("noClubsBody"), Icons.Outlined.Groups,
            accent = BookclubThemeValues.accents.lagoon, action = copy.text("clubsCreateAction"), onAction = onNavigateToCreate, sideArt = BookclubEmptyStateSideArt.Club)
        else if (clubs.size == 1) { val item = clubs.single(); ClubPaceCard(item, copy, { onOpenClub(item.id) }, { onRequestReopen(item) }) }
        else HomeCarouselPager(clubs, selectedID, key = { it.id }) { item -> ClubPaceCard(item, copy, { onOpenClub(item.id) }, { onRequestReopen(item) }) }
    }
}
