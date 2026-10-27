package com.bookclub.app.feature.badges.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.FirstBaseline
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.badges.badgeEarnedSummary
import com.bookclub.app.feature.badges.badgeFamilyTitle
import com.bookclub.app.feature.badges.models.*
import com.bookclub.app.feature.badges.state.*
import com.bookclub.app.ui.LocalBookclubTaskScope
import com.bookclub.app.ui.LocalProductCopy
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import kotlinx.coroutines.launch

@Composable
internal fun BadgeCollection(store: BadgesStore, copy: BookclubCopy, dynamicTypeSize: Float) {
    val snapshot by store.snapshots.collectAsState()
    val catalog = LocalProductCopy.current
    val taskScope = LocalBookclubTaskScope.current
    var focusReturnID by remember { mutableStateOf<String?>(null) }
    var previousSelection by remember { mutableStateOf(snapshot.selectedID) }
    LaunchedEffect(snapshot.selectedID) {
        focusReturnID = previousSelection?.takeIf { snapshot.selectedID == null }
        previousSelection = snapshot.selectedID
    }
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.pageSection)) {
        if (snapshot.state == BadgesLoadState.Failed && snapshot.items.isNotEmpty()) {
            BookclubNotice(copy.text("badgesFailedBody"), true)
            BookclubButton(copy.text("clubRetry"), { taskScope.launch { store.refresh() } }, variant = BookclubButtonVariant.Text, size = BookclubButtonSize.Medium)
        }
        Row(Modifier.fillMaxWidth()) {
            Box(Modifier.alignBy(FirstBaseline)) {
                BadgeCollectionCounter(store.earnedItems.size, snapshot.items.size, badgeEarnedSummary(catalog, copy.language, store.earnedItems.size, snapshot.items.size))
            }
            Spacer(Modifier.weight(1f))
            if (store.isRefreshing) CircularProgressIndicator(Modifier.size(BookclubIconSize.small).alignBy { it.measuredHeight }, color = BookclubThemeValues.colors.primary, strokeWidth = BookclubBadgeMetric.progressStroke)
        }
        snapshot.items.groupedByFamily().forEach { (family, items) ->
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.sectionContent)) {
                Text(badgeFamilyTitle(catalog, copy.language, family), style = BookclubThemeValues.type.headlineSmall, color = BookclubThemeValues.colors.onSurface)
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val columns = when {
                        dynamicTypeSize >= BookclubLayout.accessibilityStackFontScale -> BookclubBadgeMetric.accessibilityColumnCount
                        maxWidth < BookclubBadgeMetric.narrowWidthThreshold - BookclubSpace.containerMargin * 2 -> BookclubBadgeMetric.narrowColumnCount
                        else -> BookclubBadgeMetric.standardColumnCount
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(BookclubBadgeMetric.gridGap)) {
                        items.chunked(into = columns).forEach { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BookclubBadgeMetric.gridGap)) {
                                row.forEach { item -> BookclubAchievementTile(item, snapshot.families.firstOrNull { it.family == item.family }, copy,
                                    focusOnAppear = focusReturnID == item.id, onTap = { store.select(item.id) }, modifier = Modifier.weight(1f)) }
                                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }
    }
}
