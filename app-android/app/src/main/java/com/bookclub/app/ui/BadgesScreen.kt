package com.bookclub.app.ui

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bookclub.app.app.BadgesLoadState
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.BadgeDefinition
import com.bookclub.app.core.product.BadgeFamily
import com.bookclub.app.core.product.BadgeFamilyProgress
import com.bookclub.app.ui.components.BookclubBackHeader
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubBadgeMetric
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.PageBackdrop
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

private enum class BadgeDisplayState {
    Earned,
    InProgress,
    Locked,
}

private fun BadgeDefinition.displayState(familyProgress: BadgeFamilyProgress?): BadgeDisplayState {
    if (earnedAt != null) return BadgeDisplayState.Earned
    val current = familyProgress?.current
    val thresholdValue = threshold
    return if (
        family.wireValue in setOf("library_milestones", "reading_milestones") &&
        familyProgress?.family == family &&
        current != null && current > 0L &&
        familyProgress.nextBadgeId == id &&
        familyProgress.nextThreshold != null &&
        thresholdValue != null && thresholdValue == familyProgress.nextThreshold &&
        current < thresholdValue
    ) {
        BadgeDisplayState.InProgress
    } else {
        BadgeDisplayState.Locked
    }
}

/** The shared pushed destination. Home and Account both enter this exact screen. */
@Composable
fun BadgesScreen(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val badges = state.product.badges

    BookclubPage(
        flow = BookclubPageFlow.Page,
        backdrop = PageBackdrop.Achievements,
        isRefreshing = badges.state == BadgesLoadState.Refreshing,
        onRefresh = { actions.loadBadges(true) },
    ) {
        BookclubBackHeader(copy.text("backAction", language), actions.closeDetail)
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.inlineIconLabel)) {
            Text(
                copy.text("badgesTitle", language),
                style = BookclubThemeValues.type.headlineLarge,
                color = BookclubThemeValues.colors.onSurface,
            )
            Text(
                copy.text("badgesSubtitle", language),
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        }

        when {
            (badges.state == BadgesLoadState.Idle || badges.state == BadgesLoadState.Loading) && badges.items.isEmpty() ->
                BadgesLoadingState(copy.text("badgesLoading", language))

            badges.state == BadgesLoadState.Failed && badges.items.isEmpty() ->
                BadgesFailureState(copy, language, actions)

            badges.state == BadgesLoadState.SessionLost ->
                BookclubEmptyState(
                    title = copy.text("badgesFailedTitle", language),
                    body = copy.text("badgesFailedBody", language),
                    icon = Icons.Outlined.Lock,
                )

            badges.state == BadgesLoadState.Loaded && badges.items.isEmpty() ->
                BookclubEmptyState(
                    title = copy.text("badgesEmptyTitle", language),
                    body = copy.text("badgesEmptyBody", language),
                    icon = Icons.Outlined.EmojiEvents,
                )

            badges.items.isNotEmpty() ->
                BadgeCollection(state, copy, actions)

            else ->
                BadgesFailureState(copy, language, actions)
        }
    }
}

@Composable
private fun BadgesLoadingState(label: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
    ) {
        BookclubCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                repeat(3) {
                    Box(
                        Modifier
                            .weight(1f)
                            .size(BookclubBadgeMetric.art)
                            .background(
                                BookclubThemeValues.colors.surfaceContainerHigh,
                                RoundedCornerShape(BookclubRadius.small),
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun BadgesFailureState(copy: ProductCopy, language: ProductLanguage, actions: BookclubActions) {
    BookclubEmptyState(
        title = copy.text("badgesFailedTitle", language),
        body = copy.text("badgesFailedBody", language),
        icon = Icons.Outlined.Refresh,
        action = copy.text("clubRetry", language),
        onAction = { actions.loadBadges(true) },
    )
}

@Composable
private fun BadgeCollection(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val badges = state.product.badges
    val language = state.language
    val largeText = LocalDensity.current.fontScale >= com.bookclub.app.ui.theme.BookclubLayout.accessibilityStackFontScale
    val compactItems = badges.items.groupedByFamily()

    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.pageSection)) {
            if (badges.state == BadgesLoadState.Failed) {
                BookclubNotice(
                    text = badges.errorMessage ?: copy.text("badgesFailedBody", language),
                    isError = true,
                )
                BookclubButton(
                    label = copy.text("clubRetry", language),
                    onClick = { actions.loadBadges(true) },
                    variant = BookclubButtonVariant.Text,
                    size = BookclubButtonSize.Small,
                    fullWidth = false,
                )
            }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                badgeEarnedSummary(copy, language, badges.items.earned().size, badges.items.size),
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
            Spacer(Modifier.weight(1f))
            if (badges.state == BadgesLoadState.Refreshing) {
                androidx.compose.material3.CircularProgressIndicator(
                    modifier = Modifier.size(BookclubIconSize.medium),
                    strokeWidth = BookclubBadgeMetric.progressStroke,
                    color = BookclubThemeValues.colors.primary,
                )
            }
        }

        compactItems.forEach { (family, items) ->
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
                    badges.families.firstOrNull { it.family == family }?.let { progress ->
                        Text(
                            badgeFamilyProgress(copy, language, family, progress, items.size),
                            style = BookclubThemeValues.type.labelSmall,
                            color = BookclubThemeValues.colors.onSurfaceVariant,
                        )
                    }
                }
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val columns = when {
                        largeText -> BookclubBadgeMetric.accessibilityColumnCount
                        maxWidth < BookclubBadgeMetric.narrowWidthThreshold -> BookclubBadgeMetric.narrowColumnCount
                        else -> BookclubBadgeMetric.standardColumnCount
                    }
                    items.chunked(columns).forEach { rowItems ->
                        BadgeRow(
                            items = rowItems,
                            columns = columns,
                            selectedId = badges.selectedId,
                            familyProgress = badges.families.firstOrNull { it.family == family },
                            copy = copy,
                            language = language,
                            stackedDetail = columns <= BookclubBadgeMetric.narrowColumnCount,
                            onSelect = actions.selectBadge,
                            onClose = actions.closeBadgesDetail,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BadgeRow(
    items: List<BadgeDefinition>,
    columns: Int,
    selectedId: String?,
    familyProgress: BadgeFamilyProgress?,
    copy: ProductCopy,
    language: ProductLanguage,
    stackedDetail: Boolean,
    onSelect: (String) -> Unit,
    onClose: () -> Unit,
) {
    val tileFocusRequesters = remember(items.map { it.id }) {
        items.associate { it.id to FocusRequester() }
    }

    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.sectionContent)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(BookclubBadgeMetric.gridGap),
            verticalAlignment = Alignment.Top,
        ) {
            items.forEach { item ->
                BadgeTile(
                    item = item,
                    familyProgress = familyProgress,
                    copy = copy,
                    language = language,
                    selected = selectedId == item.id,
                    focusRequester = tileFocusRequesters.getValue(item.id),
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val isClosing = selectedId == item.id
                        onSelect(item.id)
                        if (isClosing) tileFocusRequesters.getValue(item.id).requestFocus()
                    },
                )
            }
            repeat(columns - items.size) { Spacer(Modifier.weight(1f)) }
        }

        val selected = items.firstOrNull { it.id == selectedId }
        AnimatedVisibility(visible = selected != null) {
            selected?.let {
                BadgeDetail(
                    item = it,
                    familyProgress = familyProgress,
                    copy = copy,
                    language = language,
                    stackedDetail = stackedDetail,
                    onClose = {
                        onClose()
                        tileFocusRequesters.getValue(it.id).requestFocus()
                    },
                )
            }
        }
    }
}

@Composable
private fun BadgeTile(
    item: BadgeDefinition,
    familyProgress: BadgeFamilyProgress?,
    copy: ProductCopy,
    language: ProductLanguage,
    selected: Boolean,
    focusRequester: FocusRequester,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val displayState = item.displayState(familyProgress)
    val label = badgeAccessibilityLabel(copy, language, item, familyProgress)
    val shape = RoundedCornerShape(BookclubRadius.small)
    Column(
        modifier = modifier
            .heightIn(min = BookclubSpace.minimumTouchTarget)
            .clip(shape)
            .background(
                if (selected) BookclubThemeValues.colors.primaryTint10
                else BookclubThemeValues.colors.surfaceContainerLowest,
            )
            .then(
                if (selected) Modifier.border(BookclubRadius.hairline, BookclubThemeValues.colors.primary, shape)
                else Modifier
            )
            .focusRequester(focusRequester)
            .bookclubPress(
                onClickLabel = label,
                role = Role.Button,
                shape = shape,
                onClick = onClick,
            )
            .semantics {
                contentDescription = label
                this.selected = selected
            }
            .padding(vertical = BookclubSpace.micro),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
    ) {
        BadgeMedallion(
            item,
            size = BookclubBadgeMetric.art,
            animatesOnAppear = false,
            familyProgress = familyProgress,
        )
        Text(
            badgeTitle(copy, language, item),
            modifier = Modifier.fillMaxWidth(),
            style = BookclubThemeValues.type.labelBold,
            color = BookclubThemeValues.colors.onSurface,
            textAlign = TextAlign.Center,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = displayState.icon,
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.extraSmall),
                tint = displayState.color(),
            )
            Text(
                displayState.label(copy, language),
                style = BookclubThemeValues.type.labelSmall,
                color = displayState.color(),
            )
        }
    }
}

@Composable
private fun BadgeDetail(
    item: BadgeDefinition,
    familyProgress: BadgeFamilyProgress?,
    copy: ProductCopy,
    language: ProductLanguage,
    stackedDetail: Boolean,
    onClose: () -> Unit,
) {
    val detailFocusRequester = remember { FocusRequester() }
    val detailLabel = badgeAccessibilityLabel(copy, language, item, familyProgress)
    val displayState = item.displayState(familyProgress)

    LaunchedEffect(item.id) {
        detailFocusRequester.requestFocus()
    }

    @Composable
    fun detailText(modifier: Modifier = Modifier) {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.relatedSiblings),
        ) {
            Text(
                badgeTitle(copy, language, item),
                style = BookclubThemeValues.type.headlineSmall,
                color = BookclubThemeValues.colors.onSurface,
            )
            Text(
                displayState.label(copy, language),
                style = BookclubThemeValues.type.labelBold,
                color = displayState.color(),
            )
            Text(
                badgeDescription(copy, language, item),
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
            badgeCriterion(copy, language, item)?.let {
                Text(it, style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurface)
            }
            badgeDetailProgress(copy, language, item, familyProgress)?.let {
                Text(it, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
            }
            BookclubButton(
                label = copy.text("badgeClose", language),
                onClick = onClose,
                variant = BookclubButtonVariant.Text,
                size = BookclubButtonSize.Small,
                fullWidth = false,
            )
        }
    }

    BookclubCard(
        modifier = Modifier
            .focusRequester(detailFocusRequester)
            .focusable()
            .semantics { contentDescription = detailLabel },
        contentPadding = BookclubSpace.cardPaddingLg,
    ) {
        if (stackedDetail) {
            detailText(Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth()) {
                Spacer(Modifier.weight(1f))
                key(item.id) {
                    BadgeMedallion(
                        item,
                        size = BookclubBadgeMetric.expandedArt,
                        animatesOnAppear = true,
                        familyProgress = familyProgress,
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.relatedSiblings),
                verticalAlignment = Alignment.Top,
            ) {
                detailText(Modifier.weight(1f))
                key(item.id) {
                    BadgeMedallion(
                        item,
                        size = BookclubBadgeMetric.expandedArt,
                        animatesOnAppear = true,
                        familyProgress = familyProgress,
                    )
                }
            }
        }
    }
}

@Composable
private fun BadgeMedallion(
    item: BadgeDefinition,
    size: Dp,
    animatesOnAppear: Boolean,
    familyProgress: BadgeFamilyProgress? = null,
) {
    val target = if (animatesOnAppear && ValueAnimator.areAnimatorsEnabled()) 360f else 0f
    val rotation by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(com.bookclub.app.ui.theme.BookclubMotion.badgeTurnMillis),
        label = "badge-turn-${item.id}",
    )
    val context = LocalContext.current
    val resourceID = remember(item.id) {
        if (badgeCopyIndices.containsKey(item.id)) {
            context.resources.getIdentifier(item.id, "drawable", context.packageName)
        } else {
            0
        }
    }
    val locked = item.displayState(familyProgress) == BadgeDisplayState.Locked
    val shape = RoundedCornerShape(BookclubRadius.small)

    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer { rotationY = rotation }
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        if (resourceID != 0) {
            Image(
                painter = painterResource(resourceID),
                contentDescription = null,
                modifier = Modifier.size(size),
                colorFilter = if (locked) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null,
                alpha = if (locked) 0.64f else 1f,
            )
        } else {
            Box(
                Modifier
                    .size(size)
                    .background(BookclubThemeValues.colors.primaryFixed, shape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.EmojiEvents,
                    contentDescription = null,
                    modifier = Modifier.size(BookclubIconSize.extraLarge),
                    tint = BookclubThemeValues.colors.primary,
                )
            }
        }
        if (locked) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .size(BookclubIconSize.large)
                    .background(BookclubThemeValues.colors.surfaceContainerLowest, androidx.compose.foundation.shape.CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(BookclubIconSize.small),
                    tint = BookclubThemeValues.colors.onSurface,
                )
            }
        }
    }
}

private val badgeCopyIndices = mapOf(
    "first_book_added" to 1,
    "first_club_created" to 2,
    "first_club_joined" to 3,
    "first_book_completed" to 4,
    "first_club_book_completed" to 5,
    "library_books_2" to 6,
    "library_books_5" to 7,
    "library_books_10" to 8,
    "library_books_15" to 9,
    "library_books_25" to 10,
    "library_books_50" to 11,
    "library_books_100" to 12,
    "library_books_150" to 13,
    "library_books_200" to 14,
    "library_books_250" to 15,
    "library_books_500" to 16,
    "library_books_1000" to 17,
    "reading_books_2" to 18,
    "reading_books_5" to 19,
    "reading_books_10" to 20,
    "reading_books_15" to 21,
    "reading_books_25" to 22,
    "reading_books_50" to 23,
    "reading_books_100" to 24,
    "reading_books_150" to 25,
    "reading_books_200" to 26,
    "reading_books_250" to 27,
    "reading_books_500" to 28,
    "reading_books_1000" to 29,
    "duration_under_1_day" to 30,
    "duration_under_2_days" to 31,
    "duration_under_7_days" to 32,
    "duration_under_30_days" to 33,
    "duration_over_100_through_200_days" to 34,
    "duration_over_200_through_365_days" to 35,
    "duration_over_365_days" to 36,
)

private fun badgeTitle(copy: ProductCopy, language: ProductLanguage, item: BadgeDefinition): String =
    badgeCopyIndices[item.id]?.let { copy.text("badgeTitle", language, variant = it) } ?: item.title

private fun badgeDescription(copy: ProductCopy, language: ProductLanguage, item: BadgeDefinition): String =
    badgeCopyIndices[item.id]?.let { copy.text("badgeDescription", language, variant = it) } ?: item.description

private fun badgeCriterion(copy: ProductCopy, language: ProductLanguage, item: BadgeDefinition): String? = when (item.id) {
    "duration_under_1_day" -> copy.text("badgeCriterion", language, variant = 1)
    "duration_under_2_days" -> copy.text("badgeCriterion", language, variant = 2)
    "duration_under_7_days" -> copy.text("badgeCriterion", language, variant = 3)
    "duration_under_30_days" -> copy.text("badgeCriterion", language, variant = 4)
    "duration_over_100_through_200_days" -> copy.text("badgeCriterion", language, variant = 5)
    "duration_over_200_through_365_days" -> copy.text("badgeCriterion", language, variant = 6)
    "duration_over_365_days" -> copy.text("badgeCriterion", language, variant = 7)
    else -> item.threshold?.takeIf { badgeCopyIndices.containsKey(item.id) }?.let {
        copy.text("badgeCriterion", language, variant = 8, parameters = mapOf("threshold!" to it.toString()))
    }
}

private val BadgeDisplayState.icon
    get() = when (this) {
        BadgeDisplayState.Earned -> Icons.Outlined.CheckCircle
        BadgeDisplayState.InProgress -> Icons.Outlined.HourglassBottom
        BadgeDisplayState.Locked -> Icons.Outlined.Lock
    }

private val BadgeDisplayState.labelKey
    get() = when (this) {
        BadgeDisplayState.Earned -> "badgeEarned"
        BadgeDisplayState.InProgress -> "badgeInProgress"
        BadgeDisplayState.Locked -> "badgeLocked"
    }

private fun BadgeDisplayState.label(copy: ProductCopy, language: ProductLanguage): String =
    copy.text(labelKey, language)

@Composable
private fun BadgeDisplayState.color() =
    when (this) {
        BadgeDisplayState.Earned -> BookclubThemeValues.colors.tertiary
        BadgeDisplayState.InProgress -> BookclubThemeValues.colors.primary
        BadgeDisplayState.Locked -> BookclubThemeValues.colors.onSurfaceVariant
    }

private fun badgeAccessibilityLabel(
    copy: ProductCopy,
    language: ProductLanguage,
    item: BadgeDefinition,
    familyProgress: BadgeFamilyProgress? = null,
): String {
    val displayState = item.displayState(familyProgress)
    val details = mutableListOf(
        badgeTitle(copy, language, item),
        displayState.label(copy, language),
        badgeDescription(copy, language, item),
    )
    badgeCriterion(copy, language, item)?.let(details::add)
    badgeDetailProgress(copy, language, item, familyProgress)?.let(details::add)
    item.earnedAt?.let { badgeEarnedDate(copy, language, it)?.let(details::add) }
    return details.joinToString(". ")
}

private fun badgeEarnedSummary(copy: ProductCopy, language: ProductLanguage, earned: Number, total: Number): String =
    copy.text("badgeEarnedSummary", language, parameters = mapOf("earned" to earned.toString(), "total" to total.toString()))

private fun badgeFamilyTitle(copy: ProductCopy, language: ProductLanguage, family: BadgeFamily): String =
    when (family.wireValue) {
        "first_events" -> copy.text("badgeFamilyTitle", language, variant = 1)
        "library_milestones" -> copy.text("badgeFamilyTitle", language, variant = 2)
        "reading_milestones" -> copy.text("badgeFamilyTitle", language, variant = 3)
        "duration" -> copy.text("badgeFamilyTitle", language, variant = 4)
        else -> family.wireValue
    }

private fun badgeFamilyProgress(
    copy: ProductCopy,
    language: ProductLanguage,
    family: BadgeFamily,
    progress: BadgeFamilyProgress,
    itemCount: Int,
): String {
    if (family.wireValue == "first_events" && progress.current != null) {
        return badgeEarnedSummary(copy, language, progress.current, itemCount)
    }
    return when {
        progress.current == null -> copy.text("badgeFamilyProgress", language, variant = 1)
        progress.nextThreshold != null -> copy.text(
            "badgeFamilyProgress",
            language,
            parameters = mapOf("current" to progress.current.toString(), "next" to progress.nextThreshold.toString()),
        )
        else -> copy.text("badgeFamilyProgress", language, variant = 3, parameters = mapOf("current" to progress.current.toString()))
    }
}

private fun badgeDetailProgress(
    copy: ProductCopy,
    language: ProductLanguage,
    item: BadgeDefinition,
    familyProgress: BadgeFamilyProgress?,
): String? {
    if (item.earnedAt?.let { runCatching { Instant.parse(it) }.getOrNull() } != null) {
        return badgeEarnedDate(copy, language, item.earnedAt)
    }
    if (item.displayState(familyProgress) != BadgeDisplayState.InProgress) return null
    val current = familyProgress?.current
    val threshold = item.threshold
    return if (current != null && threshold != null && threshold > current) {
        copy.text("badgeProgress", language, parameters = mapOf("current" to current.toString(), "threshold" to threshold.toString()))
    } else {
        null
    }
}

private fun badgeEarnedDate(copy: ProductCopy, language: ProductLanguage, earnedAt: String?): String? {
    val instant = earnedAt?.let { runCatching { Instant.parse(it) }.getOrNull() } ?: return null
    val locale = if (language == ProductLanguage.PortugueseBR) Locale.forLanguageTag("pt-BR") else Locale.US
    val date = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
        .withLocale(locale)
        .format(instant.atZone(ZoneId.systemDefault()))
    return copy.text(
        "badgeEarnedDate",
        language,
        parameters = mapOf("formatter.string(from: date)" to date),
    )
}

private fun List<BadgeDefinition>.groupedByFamily(): List<Pair<BadgeFamily, List<BadgeDefinition>>> {
    val groups = linkedMapOf<BadgeFamily, MutableList<BadgeDefinition>>()
    for (item in this) groups.getOrPut(item.family) { mutableListOf() }.add(item)
    return groups.map { it.key to it.value }
}

private fun List<BadgeDefinition>.earned(): List<BadgeDefinition> =
    withIndex()
        .filter { it.value.earnedAt != null }
        .sortedWith(
            compareByDescending<IndexedValue<BadgeDefinition>> {
                it.value.earnedAt?.let { value -> runCatching { Instant.parse(value) }.getOrNull() }
            }.thenBy { it.index }.thenBy { it.value.id }
        )
        .map { it.value }

/** Home's compact preview is intentionally derived from the same collection state. */
@Composable
fun HomeBadgesPreview(state: BookclubUiState, copy: ProductCopy, actions: BookclubActions) {
    val language = state.language
    val badges = state.product.badges
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                copy.text("badgesTitle", language),
                modifier = Modifier.weight(1f),
                style = BookclubThemeValues.type.headlineLarge,
                color = BookclubThemeValues.colors.onSurface,
            )
            if (badges.items.isNotEmpty()) {
                BookclubButton(
                    label = copy.text("badgeViewAll", language),
                    onClick = { actions.openDetail(com.bookclub.app.app.AppRoute.Badges()) },
                    modifier = Modifier,
                    variant = BookclubButtonVariant.Text,
                    size = BookclubButtonSize.Small,
                    fullWidth = false,
                )
            }
        }
        when {
            (badges.state == BadgesLoadState.Idle || badges.state == BadgesLoadState.Loading) && badges.items.isEmpty() ->
                BadgesLoadingState(copy.text("badgesLoading", language))
            badges.state == BadgesLoadState.Failed && badges.items.isEmpty() ->
                androidx.compose.material3.Text(
                    copy.text("badgesFailedBody", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.error,
                )
            badges.state == BadgesLoadState.SessionLost ->
                androidx.compose.material3.Text(
                    copy.text("badgesFailedBody", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.error,
                )
            badges.state == BadgesLoadState.Loaded && badges.items.isEmpty() ->
                androidx.compose.material3.Text(
                    copy.text("badgesEmptyBody", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            badges.items.isNotEmpty() -> {
                val preview = badges.items.earned().take(3).ifEmpty { badges.items.take(3) }
                if (badges.state == BadgesLoadState.Failed) {
                    androidx.compose.material3.Text(
                        badges.errorMessage ?: copy.text("badgesFailedBody", language),
                        style = BookclubThemeValues.type.bodyMedium,
                        color = BookclubThemeValues.colors.error,
                    )
                }
                BookclubCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                        preview.forEach { item ->
                            val familyProgress = badges.families.firstOrNull { it.family == item.family }
                            val label = badgeAccessibilityLabel(copy, language, item, familyProgress)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .bookclubPress(
                                        onClickLabel = label,
                                        role = Role.Button,
                                        onClick = { actions.openDetail(com.bookclub.app.app.AppRoute.Badges(item.id, expanded = true)) },
                                    )
                                    .semantics(mergeDescendants = true) {
                                        contentDescription = label
                                    }
                                    .padding(vertical = BookclubSpace.micro),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                            ) {
                                BadgeMedallion(
                                    item,
                                    size = BookclubBadgeMetric.art,
                                    animatesOnAppear = false,
                                    familyProgress = familyProgress,
                                )
                                Text(
                                    badgeTitle(copy, language, item),
                                    style = BookclubThemeValues.type.labelBold,
                                    color = BookclubThemeValues.colors.onSurface,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                    if (badges.items.earned().isEmpty()) {
                        Text(
                            badgeEarnedSummary(copy, language, 0, badges.items.size),
                            style = BookclubThemeValues.type.labelSmall,
                            color = BookclubThemeValues.colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
