package com.bookclub.app.feature.badges

import com.bookclub.app.feature.badges.models.*

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.badges.models.BadgeDefinition
import com.bookclub.app.feature.badges.models.BadgeFamilyProgress
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** The award surface is shared with previews. */
@Composable
internal fun BadgeAwardCard(
    item: BadgeDefinition,
    familyProgress: BadgeFamilyProgress?,
    copy: ProductCopy,
    language: ProductLanguage,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    animateEntrance: Boolean = true,
) = BadgeAwardCarouselCard(
    items = listOf(item),
    familyProgress = { familyProgress },
    copy = copy,
    language = language,
    onPageShown = {},
    onDone = { onDismiss() },
    onViewAll = { onDismiss() },
    modifier = modifier,
    animateEntrance = animateEntrance,
)

@Composable
internal fun BadgeAwardCarouselCard(
    items: List<BadgeDefinition>,
    familyProgress: (BadgeDefinition) -> BadgeFamilyProgress?,
    copy: ProductCopy,
    language: ProductLanguage,
    onPageShown: (String) -> Unit,
    onDone: () -> Unit,
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier,
    animateEntrance: Boolean = true,
) {
    val itemIDs = remember(items) { items.map(BadgeDefinition::id) }
    var selectedItemID by remember { mutableStateOf(items.first().id) }
    LaunchedEffect(itemIDs) {
        if (selectedItemID !in itemIDs) selectedItemID = itemIDs.first()
    }
    val boundedIndex = itemIDs.indexOf(selectedItemID).coerceIn(0, items.lastIndex)
    val currentItem = items[boundedIndex]
    val swipeThreshold = with(LocalDensity.current) { BookclubSpace.s4.toPx() }
    val move: (Int) -> Unit = { target ->
        if (target in items.indices && target != boundedIndex) selectedItemID = itemIDs[target]
    }
    LaunchedEffect(itemIDs, boundedIndex) { onPageShown(currentItem.id) }

    BookclubCard(
        modifier = modifier,
        contentPadding = BookclubSpace.cardPaddingLg,
        contentSpacing = BookclubSpace.stackMd,
    ) {
        var horizontalDistance by remember { mutableFloatStateOf(0f) }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(itemIDs, boundedIndex) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, dragAmount ->
                            horizontalDistance += dragAmount
                            change.consume()
                        },
                        onDragEnd = {
                            when {
                                horizontalDistance < -swipeThreshold -> move(boundedIndex + 1)
                                horizontalDistance > swipeThreshold -> move(boundedIndex - 1)
                            }
                            horizontalDistance = 0f
                        },
                        onDragCancel = { horizontalDistance = 0f },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            key(currentItem.id) {
                BadgeAwardPage(
                    item = currentItem,
                    familyProgress = familyProgress(currentItem),
                    copy = copy,
                    language = language,
                    animateEntrance = animateEntrance,
                )
            }
        }

        if (items.size > 1) {
            BadgeAwardPagerControls(
                page = boundedIndex + 1,
                total = items.size,
                previousEnabled = boundedIndex > 0,
                nextEnabled = boundedIndex < items.lastIndex,
                copy = copy,
                language = language,
                onPrevious = { move(boundedIndex - 1) },
                onNext = { move(boundedIndex + 1) },
            )
        }

        BookclubButton(
            label = copy.text("badgeAwardViewAll", language),
            onClick = onViewAll,
            variant = BookclubButtonVariant.Text,
        )
        BookclubButton(
            label = copy.text("badgeAwardDone", language),
            onClick = onDone,
        )
    }
}

@Composable
internal fun BadgeAwardPagerControls(
    page: Int,
    total: Int,
    previousEnabled: Boolean,
    nextEnabled: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        com.bookclub.app.ui.components.BookclubIconButton(
            icon = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
            contentDescription = copy.text("badgeAwardPrevious", language),
            onClick = onPrevious,
            enabled = previousEnabled,
            modifier = Modifier.alpha(if (previousEnabled) 1f else BookclubLayout.disabledAlpha),
            tint = BookclubThemeValues.colors.onSurface,
        )
        Text(
            text = copy.text(
                "badgeAwardPage",
                language,
                parameters = mapOf(
                    "page" to page.toString(),
                    "total" to total.toString(),
                ),
            ),
            modifier = Modifier.semantics {
                contentDescription = copy.text(
                    "badgeAwardPage",
                    language,
                    parameters = mapOf(
                        "page" to page.toString(),
                        "total" to total.toString(),
                    ),
                )
            },
            style = BookclubThemeValues.type.labelBold,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        com.bookclub.app.ui.components.BookclubIconButton(
            icon = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = copy.text("badgeAwardNext", language),
            onClick = onNext,
            enabled = nextEnabled,
            modifier = Modifier.alpha(if (nextEnabled) 1f else BookclubLayout.disabledAlpha),
            tint = BookclubThemeValues.colors.onSurface,
        )
    }
}
