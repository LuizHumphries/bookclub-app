package com.bookclub.app.feature.badges.components

import android.animation.ValueAnimator
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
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
    Column(Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
        // The art is the card's top layer: a full-bleed band that glows from a light primary tint
        // into the card surface. The medallion stays centered; only the copy is left-aligned.
        Box(Modifier.fillMaxWidth()
            .background(Brush.verticalGradient(listOf(BookclubThemeValues.colors.primaryFixed,
                BookclubThemeValues.colors.surfaceContainerLowest)))
            .padding(top = BookclubSpace.pageSection), contentAlignment = Alignment.Center) {
            BadgeEntrance(itemID = item.id, animatesEntrance = animatesEntrance,
                onSparklesChanged = { sparklesVisible = it }) {
                Box(contentAlignment = Alignment.Center) {
                    if (ValueAnimator.areAnimatorsEnabled()) BadgeAwardSparkles(isVisible = sparklesVisible)
                    BookclubAchievementMedallion(item = item, copy = copy,
                        size = BookclubBadgeMetric.expandedArt, animatesOnAppear = false, isInteractive = true)
                }
            }
        }
        Column(Modifier.padding(horizontal = BookclubSpace.pageHorizontalInset),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.relatedSiblings)) {
            Text(copy.text("badgeAwardTitle"), style = BookclubThemeValues.type.labelBold,
                color = BookclubThemeValues.colors.primary)
            Text(badgeTitle(catalog, copy.language, item), style = BookclubThemeValues.type.headlineSmall,
                color = BookclubThemeValues.colors.onSurface)
            Text(copy.text("badgeAwardBody"), style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant)
        }
    }
}
