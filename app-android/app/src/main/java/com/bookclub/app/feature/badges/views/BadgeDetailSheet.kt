package com.bookclub.app.feature.badges.views

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.badges.*
import com.bookclub.app.feature.badges.components.color
import com.bookclub.app.feature.badges.components.BadgeEntrance
import com.bookclub.app.feature.badges.components.BookclubAchievementMedallion
import com.bookclub.app.feature.badges.models.*
import com.bookclub.app.ui.LocalDismiss
import com.bookclub.app.ui.LocalProductCopy
import com.bookclub.app.ui.components.BookclubIconButton
import com.bookclub.app.ui.theme.*

@Composable
internal fun BadgeDetailSheet(item: BadgeDefinition, familyProgress: BadgeFamilyProgress?, copy: BookclubCopy) {
    val dismiss = LocalDismiss.current
    val catalog = LocalProductCopy.current
    val displayState = item.displayState(familyProgress)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().heightIn(max = maxHeight * BookclubLayout.sheetMaxHeightFraction)
            .verticalScroll(rememberScrollState()).navigationBarsPadding()
            .padding(start = BookclubSpace.pageHorizontalInset, end = BookclubSpace.pageHorizontalInset,
                top = BookclubSpace.minimumTouchTarget + BookclubSpace.s1, bottom = BookclubSpace.pageSection),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.relatedSiblings)) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                BadgeEntrance(itemID = item.id) {
                    BookclubAchievementMedallion(item = item, copy = copy, size = BookclubBadgeMetric.expandedArt,
                        familyProgress = familyProgress, animatesOnAppear = false, isInteractive = true)
                }
            }
            Text(badgeTitle(catalog, copy.language, item), Modifier.testTag("badges.detail.title"), style = BookclubThemeValues.type.headlineSmall,
                color = BookclubThemeValues.colors.onSurface)
            Text(displayState.label(catalog, copy.language), style = BookclubThemeValues.type.labelBold,
                color = if (displayState == BadgeDisplayState.Earned) displayState.color else BookclubThemeValues.colors.onSurfaceVariant)
            Text(badgeDescription(catalog, copy.language, item), style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant)
            if (item.family == BadgeFamily.Duration) badgeCriterion(catalog, copy.language, item)?.let {
                Text(it, style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurface)
            }
            badgeDetailProgress(catalog, copy.language, item, familyProgress)?.let {
                Text(it, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
            }
        }
        BookclubIconButton(icon = Icons.Outlined.Close, contentDescription = copy.text("badgeClose"),
            onClick = dismiss, modifier = Modifier.align(Alignment.TopEnd).testTag("badges.detail.close")
                .padding(top = BookclubSpace.s2, end = BookclubSpace.pageHorizontalInset)
                .background(BookclubThemeValues.colors.primaryFixed, CircleShape),
            tint = BookclubThemeValues.colors.onSurface, shape = CircleShape)
    }
}
