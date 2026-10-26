package com.bookclub.app.feature.badges

import com.bookclub.app.feature.badges.models.*

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.bookclub.app.feature.badges.state.BadgesLoadState
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.badges.models.BadgeDefinition
import com.bookclub.app.feature.badges.models.BadgeFamily
import com.bookclub.app.feature.badges.models.BadgeFamilyProgress
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubBadgeMetric
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun BadgeCollection(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val badges = state.product.badges
    val language = state.language
    val largeText = LocalDensity.current.fontScale >= com.bookclub.app.ui.theme.BookclubLayout.accessibilityStackFontScale
    val compactItems = badges.items.groupedByFamily()

    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.pageSection)) {
        if (badges.state == BadgesLoadState.Failed && badges.items.isNotEmpty()) {
            BadgeCollectionFailedBanner(
                message = badges.errorMessage ?: copy.text("badgesFailedBody", language),
                retryLabel = copy.text("clubRetry", language),
                onRetry = { actions.loadBadges(true) },
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
        ) {
            BadgeCollectionCounter(
                earned = badges.items.earned().size,
                total = badges.items.size,
                accessibilityLabel = badgeEarnedSummary(copy, language, badges.items.earned().size, badges.items.size),
            )
            Spacer(Modifier.weight(1f))
            if (badges.state == BadgesLoadState.Refreshing) {
                androidx.compose.material3.CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = BookclubBadgeMetric.progressStroke,
                    color = BookclubThemeValues.colors.primary,
                )
            }
        }

        compactItems.forEach { (family, items) ->
            BadgeFamilySection(
                family = family,
                items = items,
                families = badges.families,
                largeText = largeText,
                copy = copy,
                language = language,
                onSelect = { id -> actions.selectBadge(id) },
            )
        }
    }
}

@Composable
internal fun BadgeCollectionFailedBanner(
    message: String,
    retryLabel: String,
    onRetry: () -> Unit,
) {
    BookclubNotice(
        text = message,
        isError = true,
    )
    BookclubButton(
        label = retryLabel,
        onClick = onRetry,
        variant = BookclubButtonVariant.Text,
        size = BookclubButtonSize.Medium,
    )
}

@Composable
internal fun BadgeFamilySection(
    family: BadgeFamily,
    items: List<BadgeDefinition>,
    families: List<BadgeFamilyProgress>,
    largeText: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onSelect: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.sectionContent)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                badgeFamilyTitle(copy, language, family),
                style = BookclubThemeValues.type.headlineSmall,
                color = BookclubThemeValues.colors.onSurface,
            )
            Spacer(Modifier.weight(1f))
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val columns = when {
                largeText -> BookclubBadgeMetric.accessibilityColumnCount
                maxWidth < BookclubBadgeMetric.narrowWidthThreshold - BookclubSpace.containerMargin * 2 -> BookclubBadgeMetric.narrowColumnCount
                else -> BookclubBadgeMetric.standardColumnCount
            }
            Column(verticalArrangement = Arrangement.spacedBy(BookclubBadgeMetric.gridGap)) {
                items.chunked(columns).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(BookclubBadgeMetric.gridGap),
                    ) {
                        rowItems.forEach { item ->
                            BadgeTile(
                                item = item,
                                familyProgress = families.firstOrNull { it.family == family },
                                copy = copy,
                                language = language,
                                modifier = Modifier.weight(1f),
                                onClick = { onSelect(item.id) },
                            )
                        }
                        repeat(columns - rowItems.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}
