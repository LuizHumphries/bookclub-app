package com.bookclub.app.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bookclub.app.app.BadgesUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.badges.BadgeDefinition
import com.bookclub.app.feature.badges.BadgeDecorativePreview
import com.bookclub.app.feature.badges.BadgeMedallion
import com.bookclub.app.feature.badges.badgeAccessibilityLabel
import com.bookclub.app.feature.badges.badgeTitle
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubMotion
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** Home's compact preview is intentionally derived from the same collection state. */
@Composable
internal fun HomeBadgeFeatureCard(
    language: ProductLanguage,
    badges: BadgesUiState,
    copy: ProductCopy,
    actions: BookclubActions,
    featured: BadgeDefinition?,
) {
    val largeText = LocalDensity.current.fontScale >= com.bookclub.app.ui.theme.BookclubLayout.accessibilityStackFontScale
    val label = featured?.let { item ->
        badgeAccessibilityLabel(copy, language, item, badges.families.firstOrNull { it.family == item.family })
    } ?: copy.text("badgeExploreInvitation", language)
    BookclubCard(
        onClick = {
            // Every entry point opens the collection. The reader chooses a badge tile
            // before the detail sheet appears, including when Home has a featured coin.
            actions.openDetail(com.bookclub.app.app.AppRoute.Badges())
        },
        onClickLabel = label,
        contentPadding = 0.dp,
    ) {
        if (largeText) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = BookclubSpace.s2, vertical = BookclubSpace.stackSm),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.s2),
            ) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    HomeBadgeCoin(featured, badges, continuouslyRotates = true)
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    HomeBadgeCopy(featured, copy, language, Modifier.weight(1f))
                    HomeBadgeArrow()
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = BookclubSpace.s2, vertical = BookclubSpace.stackSm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s2),
            ) {
                HomeBadgeCoin(featured, badges, continuouslyRotates = true)
                HomeBadgeCopy(featured, copy, language, Modifier.weight(1f))
                HomeBadgeArrow()
            }
        }
    }
}

@Composable
internal fun HomeBadgeCoin(
    featured: BadgeDefinition?,
    badges: com.bookclub.app.app.BadgesUiState,
    continuouslyRotates: Boolean,
) {
    if (featured != null) {
        BadgeMedallion(
            featured,
            size = BookclubMotion.homeBadgeArt,
            familyProgress = badges.families.firstOrNull { it.family == featured.family },
            continuouslyRotates = continuouslyRotates,
        )
    } else {
        BadgeDecorativePreview(size = BookclubMotion.homeBadgeArt)
    }
}

@Composable
internal fun HomeBadgeCopy(
    featured: BadgeDefinition?,
    copy: ProductCopy,
    language: ProductLanguage,
    modifier: Modifier = Modifier,
) {
    if (featured != null) {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
        ) {
            Text(
                badgeTitle(copy, language, featured),
                style = BookclubThemeValues.type.headlineSmall,
                color = BookclubThemeValues.colors.primary,
            )
            Text(
                copy.text("badgeFeaturedInvitation", language),
                style = BookclubThemeValues.type.labelSmall,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        }
    } else {
        Text(
            copy.text("badgeExploreInvitation", language),
            modifier = modifier,
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurface,
        )
    }
}

@Composable
internal fun HomeBadgeArrow() {
    Icon(
        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
        contentDescription = null,
        modifier = Modifier.size(BookclubIconSize.medium),
        tint = BookclubThemeValues.colors.onSurfaceVariant,
    )
}

@Composable
internal fun HomeBadgeLoadingState(label: String) {
    BookclubCard(
        contentPadding = 0.dp,
        modifier = Modifier.semantics { contentDescription = label },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = BookclubSpace.s2, vertical = BookclubSpace.stackSm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s2),
        ) {
            Box(
                Modifier
                    .size(BookclubMotion.homeBadgeArt)
                    .background(BookclubThemeValues.colors.surfaceContainerHigh, CircleShape)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(0.72f)
                        .heightIn(min = BookclubSpace.s2)
                        .background(BookclubThemeValues.colors.surfaceContainerHigh, RoundedCornerShape(BookclubRadius.small))
                )
                Box(
                    Modifier
                        .fillMaxWidth(0.92f)
                        .heightIn(min = BookclubSpace.s1)
                        .background(BookclubThemeValues.colors.surfaceContainerHigh, RoundedCornerShape(BookclubRadius.small))
                )
            }
        }
    }
}
