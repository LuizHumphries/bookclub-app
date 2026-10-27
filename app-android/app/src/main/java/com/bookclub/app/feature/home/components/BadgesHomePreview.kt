package com.bookclub.app.feature.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.feature.badges.components.BadgeDecorativePreview
import com.bookclub.app.feature.badges.components.BookclubAchievementMedallion
import com.bookclub.app.feature.badges.badgeAccessibilityLabel
import com.bookclub.app.feature.badges.badgeTitle
import com.bookclub.app.feature.badges.state.BadgesStore
import com.bookclub.app.feature.badges.state.BadgesLoadState
import com.bookclub.app.ui.LocalProductCopy
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

@Composable
internal fun BadgesHomePreview(store: BadgesStore, copy: BookclubCopy, onOpen: () -> Unit) {
    val snapshot by store.snapshots.collectAsState()
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(copy.text("badgesTitle"), Modifier.weight(1f).alignByBaseline().semantics { heading() }, style = BookclubThemeValues.type.headlineLarge)
            if (store.hasLoaded && snapshot.items.isNotEmpty()) Text(copy.text("badgeViewAll"), Modifier.alignByBaseline().padding(start = BookclubSpace.s1)
                .heightIn(min = BookclubSpace.tapTarget).clickable(role = Role.Button, onClick = onOpen),
                style = BookclubThemeValues.type.labelBold, color = BookclubThemeValues.colors.primary)
        }
        when {
            store.isInitialLoading -> LoadingState(copy.text("badgesLoading"))
            snapshot.state == BadgesLoadState.Failed && snapshot.items.isEmpty() -> BookclubNotice(copy.text("badgesFailedBody"), true)
            snapshot.state == BadgesLoadState.SessionLost -> BookclubNotice(copy.text("badgesFailedBody"), true)
            else -> {
                if (snapshot.state == BadgesLoadState.Failed) BookclubNotice(copy.text("badgesFailedBody"), true)
                FeatureContent(store, copy, onOpen)
            }
        }
    }
}

@Composable
private fun FeatureContent(store: BadgesStore, copy: BookclubCopy, onOpen: () -> Unit) {
    val largeText = LocalDensity.current.fontScale >= BookclubLayout.accessibilityStackFontScale
    val featured = store.featuredItem
    val catalog = LocalProductCopy.current
    val label = featured?.let { badgeAccessibilityLabel(catalog, copy.language, it, store.families.firstOrNull { family -> family.family == it.family }) } ?: copy.text("badgeExploreInvitation")
    val press = rememberBookclubPressIndication(RectangleShape, null, null)
    BookclubCard(contentPadding = BookclubSpace.zero) {
        Column(Modifier.fillMaxWidth().clickable(remember { MutableInteractionSource() }, press, role = Role.Button, onClick = onOpen)
            .clearAndSetSemantics { contentDescription = label; role = Role.Button; onClick { onOpen(); true } }
            .padding(horizontal = BookclubSpace.s2, vertical = BookclubSpace.stackSm), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s2)) {
            if (largeText) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { FeatureCoin(store, copy) }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s2)) {
                    FeatureCopy(store, copy, Modifier.weight(1f)); Spacer(Modifier.width(BookclubSpace.s1)); FeatureChevron()
                }
            } else Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s2)) {
                FeatureCoin(store, copy); FeatureCopy(store, copy, Modifier.weight(1f)); Spacer(Modifier.width(BookclubSpace.s1)); FeatureChevron()
            }
        }
    }
}

@Composable
private fun FeatureCoin(store: BadgesStore, copy: BookclubCopy) {
    val item = store.featuredItem
    Box(Modifier.clearAndSetSemantics {}) {
        if (item != null) BookclubAchievementMedallion(item, copy = copy, size = BookclubMotion.homeBadgeArt,
            familyProgress = store.families.firstOrNull { it.family == item.family }, continuouslyRotates = true)
        else BadgeDecorativePreview(size = BookclubMotion.homeBadgeArt)
    }
}

@Composable
private fun FeatureCopy(store: BadgesStore, copy: BookclubCopy, modifier: Modifier) {
    val item = store.featuredItem
    if (item != null) Column(modifier, verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
        Text(badgeTitle(LocalProductCopy.current, copy.language, item), style = BookclubThemeValues.type.headlineSmall, color = BookclubThemeValues.colors.primary)
        Text(copy.text("badgeFeaturedInvitation"), style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
    } else Text(copy.text("badgeExploreInvitation"), modifier, style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurface)
}

@Composable
private fun FeatureChevron() { BookclubChevron(size = BookclubIconSize.small, tint = BookclubThemeValues.colors.onSurfaceVariant) }

@Composable
private fun LoadingState(label: String) {
    BookclubCard(contentPadding = BookclubSpace.zero, modifier = Modifier.semantics { contentDescription = label }) {
        Row(Modifier.padding(horizontal = BookclubSpace.s2, vertical = BookclubSpace.stackSm), horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s2)) {
            Box(Modifier.size(BookclubMotion.homeBadgeArt).background(BookclubThemeValues.colors.surfaceContainerHigh, CircleShape))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                BookclubSkeletonLine(BookclubThemeValues.type.headlineSmall)
                BookclubSkeletonLine(BookclubThemeValues.type.labelSmall, width = 150.dp)
            }
        }
    }
}
