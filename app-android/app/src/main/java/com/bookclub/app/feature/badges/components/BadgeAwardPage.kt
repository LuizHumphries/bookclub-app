package com.bookclub.app.feature.badges.components

import android.animation.ValueAnimator
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.badges.badgeTitle
import com.bookclub.app.feature.badges.models.BadgeDefinition
import com.bookclub.app.ui.LocalProductCopy
import com.bookclub.app.ui.theme.BookclubBadgeMetric
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun BadgeAwardPage(item: BadgeDefinition, copy: BookclubCopy, animatesEntrance: Boolean) {
    var sparklesVisible by remember(item.id) { mutableStateOf(false) }
    val catalog = LocalProductCopy.current
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
        BadgeEntrance(itemID = item.id, animatesEntrance = animatesEntrance,
            onSparklesChanged = { sparklesVisible = it }) {
            Box(contentAlignment = Alignment.Center) {
                if (ValueAnimator.areAnimatorsEnabled()) BadgeAwardSparkles(isVisible = sparklesVisible)
                BookclubAchievementMedallion(item = item, copy = copy,
                    size = BookclubBadgeMetric.expandedArt, animatesOnAppear = false, isInteractive = true)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.relatedSiblings)) {
            Text(copy.text("badgeAwardTitle"), style = BookclubThemeValues.type.labelBold,
                color = BookclubThemeValues.colors.primary, textAlign = TextAlign.Center)
            Text(badgeTitle(catalog, copy.language, item), style = BookclubThemeValues.type.headlineSmall,
                color = BookclubThemeValues.colors.onSurface, textAlign = TextAlign.Center)
            Text(copy.text("badgeAwardBody"), style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}
