package com.bookclub.app.feature.badges

import com.bookclub.app.feature.badges.models.*

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.badges.models.BadgeDefinition
import com.bookclub.app.feature.badges.models.BadgeFamilyProgress
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun BadgeAwardPage(
    item: BadgeDefinition,
    familyProgress: BadgeFamilyProgress?,
    copy: ProductCopy,
    language: ProductLanguage,
    animateEntrance: Boolean,
) {
    val label = badgeAccessibilityLabel(copy, language, item, familyProgress)
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
    ) {
        BadgeEntrance(
            item = item,
            familyProgress = familyProgress,
            accessibilityLabel = label,
            spinActionLabel = copy.text("badgeSpin", language),
            animatesEntrance = animateEntrance,
            showsSparkles = animateEntrance,
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.relatedSiblings),
        ) {
            Text(
                text = copy.text("badgeAwardTitle", language),
                style = BookclubThemeValues.type.labelBold,
                color = BookclubThemeValues.colors.primary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Text(
                text = badgeTitle(copy, language, item),
                style = BookclubThemeValues.type.headlineSmall,
                color = BookclubThemeValues.colors.onSurface,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Text(
                text = copy.text("badgeAwardBody", language),
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}
