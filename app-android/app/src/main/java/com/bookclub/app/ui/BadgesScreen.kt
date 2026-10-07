package com.bookclub.app.ui

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Diamond
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.bookclub.app.R
import com.bookclub.app.app.BadgesLoadState
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.BadgeDefinition
import com.bookclub.app.core.product.BadgeFamily
import com.bookclub.app.core.product.BadgeFamilyProgress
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
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubMotion
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSelection
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.PageBackdrop
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.abs
import kotlin.math.sin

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
        family.wireValue in setOf("library_milestones", "reading_milestones", "streak_milestones") &&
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
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun BadgesScreen(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val badges = state.product.badges
    val selected = badges.selectedId?.let { selectedId -> badges.items.firstOrNull { it.id == selectedId } }

    BookclubPage(
        flow = BookclubPageFlow.Page,
        backdrop = PageBackdrop.Achievements,
        isRefreshing = badges.state == BadgesLoadState.Refreshing,
        onRefresh = { actions.loadBadges(true) },
    ) {
        com.bookclub.app.ui.components.BookclubIconButton(
            icon = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = copy.text("backAction", language),
            onClick = actions.closeDetail,
            modifier = Modifier.background(BookclubThemeValues.colors.primaryFixed, CircleShape),
            tint = BookclubThemeValues.colors.onSurface,
        )
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.inlineIconLabel)) {
            Text(
                copy.text("badgesTitle", language),
                style = BookclubThemeValues.type.headlineLarge,
                color = BookclubThemeValues.colors.primary,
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
                // intentionally no CTA: session loss is handled by the authenticated shell; this state has no local recovery action.
                BookclubEmptyState(
                    title = copy.text("badgesFailedTitle", language),
                    body = copy.text("badgesFailedBody", language),
                    icon = Icons.Outlined.Lock,
                )

            badges.state == BadgesLoadState.Loaded && badges.items.isEmpty() ->
                // intentionally no CTA: badges are a session-owned read-only catalogue; an empty catalogue has no action to perform.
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

    if (selected != null) {
        // Badge detail is content-sized, but it must open fully expanded so the reader can see
        // all available copy without an initial upward drag. The detail content owns overflow
        // scrolling and caps its height below the viewport for long/accessibility text.
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            sheetState = sheetState,
            onDismissRequest = actions.closeBadgesDetail,
        ) {
            BadgeDetailSheet(
                item = selected,
                familyProgress = badges.families.firstOrNull { it.family == selected.family },
                copy = copy,
                language = language,
                onClose = actions.closeBadgesDetail,
            )
        }
    }
}

private enum class BadgeAwardDismissal { Done, ViewAll }

/** The global award surface. Its own scrim and card animations keep dismissal stationary. */
@Composable
internal fun BadgeAwardDialog(
    items: List<BadgeDefinition>,
    familyProgress: (BadgeDefinition) -> BadgeFamilyProgress?,
    copy: ProductCopy,
    language: ProductLanguage,
    onPageShown: (String) -> Unit = {},
    onDone: (List<String>) -> Unit,
    onViewAll: (List<String>) -> Unit,
    animateEntrance: Boolean = true,
) {
    if (items.isEmpty()) return
    // Freeze the visible batch when the native Dialog mounts. Refreshes can append
    // new unseen awards while this card is open, but those belong to the next card.
    val visibleBatchIDs = remember { items.map(BadgeDefinition::id) }
    val visibleItems = visibleBatchIDs.mapNotNull { id -> items.firstOrNull { it.id == id } }
    if (visibleItems.isEmpty()) return
    // Keep the dismissal phase independent of queue updates. A new server response
    // during the exit must not resurrect the card or acknowledge that new award.
    var dismissal by remember { mutableStateOf<BadgeAwardDismissal?>(null) }
    var dismissalBatchIDs by remember { mutableStateOf<List<String>>(emptyList()) }
    Dialog(
        onDismissRequest = {
            if (dismissal == null) {
                dismissalBatchIDs = visibleBatchIDs
                dismissal = BadgeAwardDismissal.Done
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect { window?.setDimAmount(0f) }
        val cardAlpha by animateFloatAsState(
            targetValue = if (dismissal == null) 1f else 0f,
            animationSpec = tween(BookclubMotion.baseMillis, easing = BookclubMotion.pressEasing),
            label = "badge-award-card-alpha",
        )
        val cardOffset by androidx.compose.animation.core.animateDpAsState(
            targetValue = if (dismissal == null) 0.dp else BookclubSpace.s2,
            animationSpec = tween(BookclubMotion.baseMillis, easing = BookclubMotion.pressEasing),
            label = "badge-award-card-offset",
        )
        val scrimAlpha by animateFloatAsState(
            targetValue = if (dismissal == null) 1f else 0f,
            animationSpec = tween(BookclubMotion.baseMillis, easing = BookclubMotion.pressEasing),
            label = "badge-award-scrim-alpha",
        )
        val requestDismissal: (BadgeAwardDismissal) -> Unit = { action ->
            if (dismissal == null) {
                dismissalBatchIDs = visibleBatchIDs
                dismissal = action
            }
        }
        LaunchedEffect(dismissal) {
            val action = dismissal ?: return@LaunchedEffect
            delay(BookclubMotion.baseMillis.toLong())
            val batchIDs = dismissalBatchIDs
            when (action) {
                BadgeAwardDismissal.Done -> onDone(batchIDs)
                BadgeAwardDismissal.ViewAll -> onViewAll(batchIDs)
            }
        }
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = BookclubLayout.sheetScrimAlpha * scrimAlpha))
                    .pointerInput(Unit) {
                        detectTapGestures {
                            requestDismissal(BadgeAwardDismissal.Done)
                        }
                    },
            )
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(BookclubSpace.containerMargin)
                    .offset(y = cardOffset)
                    .alpha(cardAlpha),
                contentAlignment = Alignment.Center,
            ) {
                BadgeAwardCarouselCard(
                    items = visibleItems,
                    familyProgress = familyProgress,
                    copy = copy,
                    language = language,
                    onPageShown = onPageShown,
                    onDone = { requestDismissal(BadgeAwardDismissal.Done) },
                    onViewAll = { requestDismissal(BadgeAwardDismissal.ViewAll) },
                    modifier = Modifier
                        .widthIn(max = BookclubBadgeMetric.awardMaxWidth)
                        .fillMaxWidth()
                        .heightIn(max = maxHeight)
                        .verticalScroll(rememberScrollState()),
                    animateEntrance = animateEntrance,
                )
            }
        }
    }
}

/** Compatibility surface for deterministic one-badge previews. */
@Composable
internal fun BadgeAwardDialog(
    item: BadgeDefinition,
    familyProgress: BadgeFamilyProgress?,
    copy: ProductCopy,
    language: ProductLanguage,
    onDismiss: () -> Unit,
) = BadgeAwardDialog(
    items = listOf(item),
    familyProgress = { familyProgress },
    copy = copy,
    language = language,
    onDone = { onDismiss() },
    onViewAll = { onDismiss() },
)

/** The award surface is shared with deterministic screenshot previews. */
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val previousEnabled = boundedIndex > 0
                com.bookclub.app.ui.components.BookclubIconButton(
                    icon = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                    contentDescription = copy.text("badgeAwardPrevious", language),
                    onClick = { move(boundedIndex - 1) },
                    enabled = previousEnabled,
                    modifier = Modifier.alpha(if (previousEnabled) 1f else BookclubLayout.disabledAlpha),
                    tint = BookclubThemeValues.colors.onSurface,
                )
                Text(
                    text = copy.text(
                        "badgeAwardPage",
                        language,
                        parameters = mapOf(
                            "page" to (boundedIndex + 1).toString(),
                            "total" to items.size.toString(),
                        ),
                    ),
                    modifier = Modifier.semantics {
                        contentDescription = copy.text(
                            "badgeAwardPage",
                            language,
                            parameters = mapOf(
                                "page" to (boundedIndex + 1).toString(),
                                "total" to items.size.toString(),
                            ),
                        )
                    },
                    style = BookclubThemeValues.type.labelBold,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
                val nextEnabled = boundedIndex < items.lastIndex
                com.bookclub.app.ui.components.BookclubIconButton(
                    icon = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = copy.text("badgeAwardNext", language),
                    onClick = { move(boundedIndex + 1) },
                    enabled = nextEnabled,
                    modifier = Modifier.alpha(if (nextEnabled) 1f else BookclubLayout.disabledAlpha),
                    tint = BookclubThemeValues.colors.onSurface,
                )
            }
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
private fun BadgeAwardPage(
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

@Composable
private fun BadgeEntrance(
    item: BadgeDefinition,
    familyProgress: BadgeFamilyProgress?,
    accessibilityLabel: String,
    spinActionLabel: String,
    animatesEntrance: Boolean = true,
    showsSparkles: Boolean = false,
) {
    val enabled = ValueAnimator.areAnimatorsEnabled()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var lifecycleActive by remember(lifecycle) {
        mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            lifecycleActive = event == androidx.lifecycle.Lifecycle.Event.ON_RESUME ||
                (event != androidx.lifecycle.Lifecycle.Event.ON_PAUSE && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val inspectionMode = LocalInspectionMode.current
    val entranceAnimating = enabled && lifecycleActive && !inspectionMode && animatesEntrance
    val progress = remember(item.id) { Animatable(if (entranceAnimating) 0f else 1f) }
    val scale = remember(item.id) { Animatable(if (entranceAnimating) BookclubMotion.badgeAwardInitialScale else 1f) }
    var sparkleVisible by remember(item.id) { mutableStateOf(false) }

    LaunchedEffect(item.id, entranceAnimating, showsSparkles, animatesEntrance) {
        if (!entranceAnimating) {
            progress.snapTo(1f)
            scale.snapTo(1f)
            sparkleVisible = false
            return@LaunchedEffect
        }
        progress.snapTo(0f)
        scale.snapTo(BookclubMotion.badgeAwardInitialScale)
        sparkleVisible = false
        coroutineScope {
            launch {
                progress.animateTo(
                    1f,
                    tween(BookclubMotion.burstMillis, easing = BookclubMotion.burstEasing),
                )
            }
            launch {
                scale.animateTo(
                    1f + BookclubMotion.badgeAwardZoomOvershoot,
                    tween(BookclubMotion.burstMillis, easing = BookclubMotion.burstEasing),
                )
                scale.animateTo(
                    1f,
                    tween(BookclubMotion.baseMillis, easing = BookclubMotion.pressEasing),
                )
            }
            if (showsSparkles) {
                launch {
                    delay(BookclubMotion.badgeAwardSparklesDelayMillis.toLong())
                    if (kotlinx.coroutines.currentCoroutineContext().isActive) sparkleVisible = true
                }
            }
        }
    }

    Box(
        modifier = Modifier.graphicsLayer {
            translationY = BookclubMotion.badgeAwardRiseDistance.toPx() * (1f - progress.value)
            scaleX = scale.value
            scaleY = scale.value
            rotationY = 360f * progress.value
            cameraDistance = BookclubMotion.badgeCameraDistance * density
        },
        contentAlignment = Alignment.Center,
    ) {
        if (showsSparkles) BadgeAwardSparkles(visible = sparkleVisible, animate = entranceAnimating)
        BadgeMedallion(
            item = item,
            size = BookclubBadgeMetric.expandedArt,
            familyProgress = familyProgress,
            interactive = true,
            accessibilityLabel = accessibilityLabel,
            spinActionLabel = spinActionLabel,
        )
    }
}

@Composable
internal fun BadgeAwardSparkles(
    visible: Boolean,
    animate: Boolean = true,
    modifier: Modifier = Modifier.size(BookclubBadgeMetric.expandedArt),
) {
    val enabled = ValueAnimator.areAnimatorsEnabled()
    if (!enabled && animate) return
    val progress = if (animate) {
        animateFloatAsState(
            targetValue = if (visible) 1f else 0f,
            animationSpec = tween(BookclubMotion.burstMillis, easing = BookclubMotion.burstEasing),
            label = "badge-award-sparkles",
        ).value
    } else if (visible) 1f else 0f
    Box(modifier, contentAlignment = Alignment.Center) {
        repeat(BookclubSelection.sparkCount) { index ->
            val angle = index.toFloat() * 2f * Math.PI.toFloat() / BookclubSelection.sparkCount
            Icon(
                imageVector = if (index % 2 == 0) Icons.Outlined.AutoAwesome else Icons.Outlined.Diamond,
                contentDescription = null,
                modifier = Modifier
                    .size(BookclubSelection.sparkSize)
                    .offset(
                        x = BookclubSelection.sparkRadius * cos(angle.toDouble()).toFloat() * progress,
                        y = BookclubSelection.sparkRadius * sin(angle.toDouble()).toFloat() * progress,
                    )
                    .graphicsLayer { rotationZ = BookclubSelection.sparkRotation * index * progress }
                    .graphicsLayer { alpha = progress }
                    .clearAndSetSemantics { },
                tint = listOf(
                    BookclubThemeValues.colors.primary,
                    BookclubThemeValues.colors.secondary,
                    BookclubThemeValues.colors.tertiary,
                )[index % 3],
            )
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
            BadgeCollectionCounter(
                earned = badges.items.earned().size,
                total = badges.items.size,
                accessibilityLabel = badgeEarnedSummary(copy, language, badges.items.earned().size, badges.items.size),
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
                                        familyProgress = badges.families.firstOrNull { it.family == family },
                                        copy = copy,
                                        language = language,
                                        modifier = Modifier.weight(1f),
                                        onClick = { actions.selectBadge(item.id) },
                                    )
                                }
                                repeat(columns - rowItems.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BadgeCollectionCounter(earned: Int, total: Int, accessibilityLabel: String) {
    fun padded(value: Int): String {
        val text = value.toString()
        return if (text.length >= 2) text else "0$text"
    }

    Row(
        modifier = Modifier.semantics { contentDescription = accessibilityLabel },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            padded(earned),
            style = BookclubThemeValues.type.headlineSmall,
            color = BookclubThemeValues.colors.primary,
        )
        Text(
            "/",
            style = BookclubThemeValues.type.headlineSmall,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        Text(
            padded(total),
            style = BookclubThemeValues.type.headlineSmall,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun BadgeTile(
    item: BadgeDefinition,
    familyProgress: BadgeFamilyProgress?,
    copy: ProductCopy,
    language: ProductLanguage,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val label = badgeAccessibilityLabel(copy, language, item, familyProgress)
    Box(
        modifier = modifier
            .heightIn(min = BookclubSpace.minimumTouchTarget)
            .bookclubPress(
                onClickLabel = label,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics {
                contentDescription = label
            }
            .padding(vertical = BookclubSpace.micro),
        contentAlignment = Alignment.Center,
    ) {
        BadgeMedallion(item, size = BookclubBadgeMetric.art, familyProgress = familyProgress)
    }
}

@Composable
fun BadgeDetailSheet(
    item: BadgeDefinition,
    familyProgress: BadgeFamilyProgress?,
    copy: ProductCopy,
    language: ProductLanguage,
    onClose: () -> Unit,
) {
    val displayState = item.displayState(familyProgress)
    val medalLabel = badgeAccessibilityLabel(copy, language, item, familyProgress)

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxHeight * BookclubLayout.sheetMaxHeightFraction)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(
                    start = BookclubSpace.cardPaddingLg,
                    end = BookclubSpace.cardPaddingLg,
                    top = BookclubSpace.cardPaddingLg + BookclubSpace.minimumTouchTarget + BookclubSpace.s1,
                    bottom = BookclubSpace.cardPaddingLg,
                ),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.relatedSiblings),
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                BadgeEntrance(
                    item = item,
                    familyProgress = familyProgress,
                    accessibilityLabel = medalLabel,
                    spinActionLabel = copy.text("badgeSpin", language),
                )
            }
            Text(
                badgeTitle(copy, language, item),
                style = BookclubThemeValues.type.headlineSmall,
                color = BookclubThemeValues.colors.onSurface,
            )
            Text(
                displayState.label(copy, language),
                style = BookclubThemeValues.type.labelBold,
                color = if (displayState == BadgeDisplayState.Earned) {
                    displayState.color()
                } else {
                    BookclubThemeValues.colors.onSurfaceVariant
                },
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
        }
        com.bookclub.app.ui.components.BookclubIconButton(
            icon = Icons.Outlined.Close,
            contentDescription = copy.text("badgeClose", language),
            onClick = onClose,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = BookclubSpace.s2, end = BookclubSpace.cardPaddingLg)
                .background(BookclubThemeValues.colors.primaryFixed, CircleShape),
            tint = BookclubThemeValues.colors.onSurface,
            shape = CircleShape,
        )
    }
}

@Composable
internal fun BadgeMedallion(
    item: BadgeDefinition,
    size: Dp,
    familyProgress: BadgeFamilyProgress? = null,
    interactive: Boolean = false,
    accessibilityLabel: String? = null,
    spinActionLabel: String? = null,
    continuouslyRotates: Boolean = false,
) {
    val enabled = ValueAnimator.areAnimatorsEnabled()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var lifecycleActive by remember(lifecycle) {
        mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            lifecycleActive = event == androidx.lifecycle.Lifecycle.Event.ON_RESUME ||
                (event != androidx.lifecycle.Lifecycle.Event.ON_PAUSE && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val continuousTurn = if (continuouslyRotates && lifecycleActive && enabled) {
        val infiniteTransition = rememberInfiniteTransition(label = "badge-continuous")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(BookclubMotion.badgeContinuousTurnMillis, easing = LinearEasing),
            ),
            label = "badge-continuous-turn",
        ).value
    } else {
        0f
    }
    var targetTurn by remember(item.id) { mutableFloatStateOf(0f) }
    val settledTurn by animateFloatAsState(
        targetValue = targetTurn,
        animationSpec = tween(BookclubMotion.badgeTurnMillis),
        label = "badge-settle-${item.id}",
    )
    var dragTurn by remember(item.id) { mutableFloatStateOf(0f) }
    val haptic = LocalHapticFeedback.current
    val resourceID = remember(item.id) { badgeArtworkResourceId(item.id) }
    val displayState = item.displayState(familyProgress)
    val locked = displayState == BadgeDisplayState.Locked
    val inProgress = displayState == BadgeDisplayState.InProgress

    fun spinOnce() {
        if (enabled) {
            targetTurn += 360f
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                rotationY = settledTurn + dragTurn +
                    if (continuouslyRotates && lifecycleActive && enabled) continuousTurn else 0f
                cameraDistance = BookclubMotion.badgeCameraDistance * density
            }
            .then(
                if (interactive) Modifier.pointerInput(item.id, enabled) {
                    detectDragGestures(
                        onDrag = { change, amount ->
                            if (!enabled) return@detectDragGestures
                            dragTurn += amount.x / BookclubMotion.badgeDragSensitivity
                        },
                        onDragEnd = {
                            if (!enabled) return@detectDragGestures
                            val currentTurn = targetTurn + dragTurn
                            val direction = if (dragTurn >= 0f) 1f else -1f
                            val projectedTurn = currentTurn
                            val settledTarget = if (direction > 0f) {
                                val next = ceil(projectedTurn / 360f) * 360f
                                if (next == currentTurn) currentTurn + 360f else next
                            } else {
                                val next = floor(projectedTurn / 360f) * 360f
                                if (next == currentTurn) currentTurn - 360f else next
                            }
                            targetTurn = settledTarget
                            dragTurn = 0f
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        onDragCancel = { dragTurn = 0f },
                    )
                } else Modifier
            )
            .then(
                if (interactive && accessibilityLabel != null) {
                    Modifier
                        .semantics { contentDescription = accessibilityLabel }
                        .bookclubPress(
                            enabled = enabled,
                            onClickLabel = spinActionLabel,
                            role = Role.Button,
                            shape = CircleShape,
                            showIndication = false,
                            onClick = ::spinOnce,
                        )
                } else Modifier
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (resourceID != 0) {
            Image(
                painter = painterResource(resourceID),
                contentDescription = null,
                modifier = Modifier.size(size),
                colorFilter = if (locked || inProgress) {
                    ColorFilter.colorMatrix(
                        ColorMatrix().apply {
                            setToSaturation(if (locked) 0f else BookclubMotion.badgeInProgressSaturation)
                        },
                    )
                } else null,
                alpha = when {
                    locked -> 0.64f
                    inProgress -> BookclubMotion.badgeInProgressOpacity
                    else -> 1f
                },
            )
        } else {
            val streakDays = streakBadgeDays(item.id)
            Box(
                Modifier
                    .size(size)
                    .background(
                        BookclubThemeValues.colors.primaryFixed.copy(
                            alpha = if (inProgress) BookclubMotion.badgeInProgressOpacity else 1f,
                        ),
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                // Unknown definitions stay as a quiet coin until the asset catalog catches up.
                if (streakDays != null) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.LocalFireDepartment,
                            contentDescription = null,
                            tint = BookclubThemeValues.colors.primary,
                            modifier = Modifier.size(size * 0.42f),
                        )
                        Text(
                            text = streakDays.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            color = BookclubThemeValues.colors.primary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        if (displayState == BadgeDisplayState.Earned) {
            Box(
                Modifier
                    .size(size)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                BookclubThemeValues.colors.onGradient.copy(alpha = BookclubMotion.badgeLightOpacity),
                                Color.Transparent,
                                BookclubThemeValues.colors.primary.copy(alpha = BookclubMotion.badgeSecondaryLightOpacity),
                            )
                        ),
                        CircleShape,
                    )
            )
        }
    }
}

@Composable
private fun BadgeDecorativePreview(size: Dp) {
    val enabled = ValueAnimator.areAnimatorsEnabled()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var lifecycleActive by remember(lifecycle) {
        mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            lifecycleActive = event == androidx.lifecycle.Lifecycle.Event.ON_RESUME ||
                (event != androidx.lifecycle.Lifecycle.Event.ON_PAUSE && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    var assetIndex by remember { mutableIntStateOf(0) }
    val turn = remember { Animatable(0f) }
    val resourceID = badgePreviewAssetResourceIDs[assetIndex]

    LaunchedEffect(enabled, lifecycleActive) {
        if (!enabled || !lifecycleActive) {
            turn.snapTo(0f)
            return@LaunchedEffect
        }
        while (true) {
            delay(BookclubMotion.badgePreviewPauseMillis.toLong())
            turn.animateTo(90f, tween(BookclubMotion.badgeTurnMillis / 2))
            var next = assetIndex
            while (next == assetIndex && badgePreviewAssetResourceIDs.size > 1) {
                next = (0 until badgePreviewAssetResourceIDs.size).random()
            }
            assetIndex = next
            turn.animateTo(360f, tween(BookclubMotion.badgeTurnMillis / 2))
            turn.snapTo(0f)
        }
    }

    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                rotationY = turn.value
                cameraDistance = BookclubMotion.badgeCameraDistance * density
            },
        contentAlignment = Alignment.Center,
    ) {
        if (resourceID != 0) {
            Image(
                painter = painterResource(resourceID),
                contentDescription = null,
                modifier = Modifier.size(size),
            )
        } else {
            Box(Modifier.size(size).background(BookclubThemeValues.colors.primaryFixed, CircleShape))
        }
        Box(
            Modifier
                .size(size)
                .background(
                    Brush.linearGradient(
                        listOf(
                            BookclubThemeValues.colors.onGradient.copy(alpha = BookclubMotion.badgeLightOpacity),
                            Color.Transparent,
                            BookclubThemeValues.colors.primary.copy(alpha = BookclubMotion.badgeSecondaryLightOpacity),
                        )
                    ),
                    CircleShape,
                )
        )
    }
}

internal val badgeArtworkResourceIDs = mapOf(
    "alpha_tester" to R.drawable.alpha_tester,
    "first_book_added" to R.drawable.first_book_added,
    "first_club_created" to R.drawable.first_club_created,
    "first_club_joined" to R.drawable.first_club_joined,
    "first_book_completed" to R.drawable.first_book_completed,
    "first_club_book_completed" to R.drawable.first_club_book_completed,
    "first_reaction" to R.drawable.first_reaction,
    "first_annotation" to R.drawable.first_annotation,
    "library_books_2" to R.drawable.library_books_2,
    "library_books_5" to R.drawable.library_books_5,
    "library_books_10" to R.drawable.library_books_10,
    "library_books_15" to R.drawable.library_books_15,
    "library_books_25" to R.drawable.library_books_25,
    "library_books_50" to R.drawable.library_books_50,
    "library_books_100" to R.drawable.library_books_100,
    "library_books_150" to R.drawable.library_books_150,
    "library_books_200" to R.drawable.library_books_200,
    "library_books_250" to R.drawable.library_books_250,
    "library_books_500" to R.drawable.library_books_500,
    "library_books_1000" to R.drawable.library_books_1000,
    "reading_books_2" to R.drawable.reading_books_2,
    "reading_books_5" to R.drawable.reading_books_5,
    "reading_books_10" to R.drawable.reading_books_10,
    "reading_books_15" to R.drawable.reading_books_15,
    "reading_books_25" to R.drawable.reading_books_25,
    "reading_books_50" to R.drawable.reading_books_50,
    "reading_books_100" to R.drawable.reading_books_100,
    "reading_books_150" to R.drawable.reading_books_150,
    "reading_books_200" to R.drawable.reading_books_200,
    "reading_books_250" to R.drawable.reading_books_250,
    "reading_books_500" to R.drawable.reading_books_500,
    "reading_books_1000" to R.drawable.reading_books_1000,
    "duration_under_1_day" to R.drawable.duration_under_1_day,
    "duration_under_2_days" to R.drawable.duration_under_2_days,
    "duration_under_7_days" to R.drawable.duration_under_7_days,
    "duration_under_30_days" to R.drawable.duration_under_30_days,
    "duration_over_100_through_200_days" to R.drawable.duration_over_100_through_200_days,
    "duration_over_200_through_365_days" to R.drawable.duration_over_200_through_365_days,
    "duration_over_365_days" to R.drawable.duration_over_365_days,
)

/** Streak medallions are drawn from the flame glyph and day count; ids are `streak_days_{n}`. */
internal fun streakBadgeDays(id: String): Int? =
    id.removePrefix("streak_days_").takeIf { it != id }?.toIntOrNull()

internal fun badgeArtworkResourceId(id: String): Int = badgeArtworkResourceIDs[id] ?: 0

internal val badgePreviewAssetResourceIDs = listOf(
    R.drawable.alpha_tester,
    R.drawable.first_book_added,
    R.drawable.first_club_created,
    R.drawable.first_club_joined,
    R.drawable.first_book_completed,
    R.drawable.first_club_book_completed,
    R.drawable.first_reaction,
    R.drawable.first_annotation,
    R.drawable.library_books_2,
    R.drawable.library_books_5,
    R.drawable.reading_books_2,
    R.drawable.duration_under_1_day,
)

private val badgeCopyIndices = mapOf(
    "first_book_added" to 1,
    "first_club_created" to 2,
    "first_club_joined" to 3,
    "first_book_completed" to 4,
    "first_club_book_completed" to 5,
    "first_reaction" to 6,
    "first_annotation" to 7,
    "library_books_2" to 8,
    "library_books_5" to 9,
    "library_books_10" to 10,
    "library_books_15" to 11,
    "library_books_25" to 12,
    "library_books_50" to 13,
    "library_books_100" to 14,
    "library_books_150" to 15,
    "library_books_200" to 16,
    "library_books_250" to 17,
    "library_books_500" to 18,
    "library_books_1000" to 19,
    "reading_books_2" to 20,
    "reading_books_5" to 21,
    "reading_books_10" to 22,
    "reading_books_15" to 23,
    "reading_books_25" to 24,
    "reading_books_50" to 25,
    "reading_books_100" to 26,
    "reading_books_150" to 27,
    "reading_books_200" to 28,
    "reading_books_250" to 29,
    "reading_books_500" to 30,
    "reading_books_1000" to 31,
    "duration_under_1_day" to 32,
    "duration_under_2_days" to 33,
    "duration_under_7_days" to 34,
    "duration_under_30_days" to 35,
    "duration_over_100_through_200_days" to 36,
    "duration_over_200_through_365_days" to 37,
    "duration_over_365_days" to 38,
    "streak_days_3" to 39,
    "streak_days_5" to 40,
    "streak_days_7" to 41,
    "streak_days_14" to 42,
    "streak_days_21" to 43,
    "streak_days_30" to 44,
    "streak_days_50" to 45,
    "streak_days_100" to 46,
    "streak_days_200" to 47,
    "streak_days_365" to 48,
    "alpha_tester" to 49,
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
    else -> null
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

private fun badgeCollectionHeader(copy: ProductCopy, language: ProductLanguage, earned: Int, total: Int): String {
    if (earned == 0) {
        return copy.text("badgeCollectionHeader", language, parameters = mapOf("earned" to "0", "total" to total.toString(), "remaining" to total.toString()))
    }
    val remaining = (total - earned).coerceAtLeast(0)
    return copy.text("badgeCollectionHeader", language, parameters = mapOf("earned" to earned.toString(), "total" to total.toString(), "remaining" to remaining.toString()))
}

internal fun badgeFamilyTitle(copy: ProductCopy, language: ProductLanguage, family: BadgeFamily): String =
    when (family.wireValue.trim().lowercase(Locale.ROOT)) {
        "first_events" -> copy.text("badgeFamilyTitle", language, variant = 1)
        "special", "specials" -> copy.text("badgeSpecialsTitle", language)
        "library_milestones" -> copy.text("badgeFamilyTitle", language, variant = 2)
        "reading_milestones" -> copy.text("badgeFamilyTitle", language, variant = 3)
        "duration" -> copy.text("badgeFamilyTitle", language, variant = 4)
        "streak_milestones" -> copy.text("badgeFamilyTitle", language, variant = 5)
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

internal fun List<BadgeDefinition>.groupedByFamily(): List<Pair<BadgeFamily, List<BadgeDefinition>>> {
    val groups = linkedMapOf<BadgeFamily, MutableList<BadgeDefinition>>()
    for (item in this) {
        val family = BadgeFamily.fromWire(item.family.wireValue)
        groups.getOrPut(family) { mutableListOf() }.add(item)
    }
    fun order(family: BadgeFamily): Int = when (family) {
        BadgeFamily.FirstEvents -> 0
        BadgeFamily.Specials -> 1
        BadgeFamily.LibraryMilestones -> 2
        BadgeFamily.ReadingMilestones -> 3
        BadgeFamily.Duration -> 4
        BadgeFamily.StreakMilestones -> 5
        else -> 6
    }
    return groups.entries
        .mapIndexed { index, entry -> index to (entry.key to entry.value) }
        .sortedWith(compareBy({ order(it.second.first) }, { it.first }))
        .map { it.second }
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
private fun HomeBadgeFeatureCard(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
    featured: BadgeDefinition?,
) {
    val language = state.language
    val badges = state.product.badges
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
private fun HomeBadgeCoin(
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
private fun HomeBadgeCopy(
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
private fun HomeBadgeArrow() {
    Icon(
        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
        contentDescription = null,
        modifier = Modifier.size(BookclubIconSize.medium),
        tint = BookclubThemeValues.colors.onSurfaceVariant,
    )
}

@Composable
private fun HomeBadgeLoadingState(label: String) {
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
                HomeBadgeLoadingState(copy.text("badgesLoading", language))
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
                HomeBadgeFeatureCard(state, copy, actions, featured = null)
            badges.items.isNotEmpty() -> {
                val featured = badges.items.firstOrNull { it.earnedAt != null }
                if (badges.state == BadgesLoadState.Failed) {
                    androidx.compose.material3.Text(
                        badges.errorMessage ?: copy.text("badgesFailedBody", language),
                        style = BookclubThemeValues.type.bodyMedium,
                        color = BookclubThemeValues.colors.error,
                    )
                }
                HomeBadgeFeatureCard(state, copy, actions, featured = featured)
            }
        }
    }
}
