package com.bookclub.app.feature.badges.views

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.badges.components.BadgeAwardPage
import com.bookclub.app.feature.badges.models.BadgeDefinition
import com.bookclub.app.ui.LocalBookclubTaskScope
import com.bookclub.app.ui.LocalAuthService
import com.bookclub.app.ui.LocalDismiss
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class Dismissal { Done, ViewAll }

/** One fixed scrim and one independently animated carousel, matching the Swift modal. */
@Composable
internal fun BadgeAwardModal(
    items: List<BadgeDefinition>,
    copy: BookclubCopy,
    animatesEntrance: Boolean = true,
    onPageAppeared: ((String) -> Unit)? = null,
    onDone: ((List<String>) -> Unit)? = null,
    onViewAll: ((List<String>) -> Unit)? = null,
) {
    val dismiss = LocalDismiss.current
    val scope = LocalBookclubTaskScope.current
    val animationScope = rememberCoroutineScope()
    val auth = LocalAuthService.current
    val accountID = remember(auth) { auth.currentUser?.id }
    val sessionGeneration = remember(auth) { auth.sessionGeneration }
    fun isCurrentSession() = accountID != null && auth.currentUser?.id == accountID &&
        auth.sessionGeneration == sessionGeneration
    val reduced = !ValueAnimator.areAnimatorsEnabled()
    val density = LocalDensity.current
    var presentedAwardIDs by remember { mutableStateOf(emptySet<String>()) }
    var hasRequestedDismissal by remember { mutableStateOf(false) }
    val pageHeights = remember { mutableStateMapOf<String, androidx.compose.ui.unit.Dp>() }
    val cardOpacity = remember { Animatable(1f) }
    val cardOffset = remember { Animatable(0f) }
    val scrimOpacity = remember { Animatable(1f) }
    val displayedItems = if (presentedAwardIDs.isEmpty()) items else items.filter { it.id in presentedAwardIDs }
    val pagerHeight = displayedItems.mapNotNull { pageHeights[it.id] }.maxOrNull() ?: 0.dp
    val pager = rememberPagerState(pageCount = { displayedItems.size })
    val boundedIndex = if (displayedItems.isEmpty()) 0 else pager.currentPage.coerceIn(displayedItems.indices)
    val currentDone by rememberUpdatedState(onDone)
    val currentViewAll by rememberUpdatedState(onViewAll)
    val currentPageAppeared by rememberUpdatedState(onPageAppeared)
    val initialPagerHeight = BookclubBadgeMetric.expandedArt + BookclubSpace.pageSection * 2 +
        BookclubSpace.stackMd * 2 + BookclubSpace.stackLg

    fun requestDismissal(action: Dismissal) {
        if (hasRequestedDismissal || !isCurrentSession()) return
        hasRequestedDismissal = true
        val ids = if (presentedAwardIDs.isEmpty()) items.map { it.id } else presentedAwardIDs.toList()
        if (!reduced) {
            animationScope.launch { cardOpacity.animateTo(0f, tween(BookclubMotion.baseMillis, easing = BookclubMotion.pressEasing)) }
            animationScope.launch { cardOffset.animateTo(1f, tween(BookclubMotion.baseMillis, easing = BookclubMotion.pressEasing)) }
            animationScope.launch { scrimOpacity.animateTo(0f, tween(BookclubMotion.baseMillis, easing = BookclubMotion.pressEasing)) }
        }
        scope.launch {
            if (reduced) {
                cardOpacity.snapTo(1f); cardOffset.snapTo(0f); scrimOpacity.snapTo(1f)
            } else {
                delay(BookclubMotion.baseMillis.toLong())
            }
            if (!isCurrentSession()) return@launch
            when (action) {
                Dismissal.Done -> currentDone?.invoke(ids) ?: dismiss()
                Dismissal.ViewAll -> currentViewAll?.invoke(ids) ?: dismiss()
            }
        }
    }
    LaunchedEffect(items.map { it.id }) {
        val newIDs = items.map { it.id }.toSet()
        if (presentedAwardIDs.isEmpty() || presentedAwardIDs.intersect(newIDs).isEmpty()) {
            presentedAwardIDs = newIDs
            if (items.isNotEmpty()) pager.scrollToPage(0)
            hasRequestedDismissal = false
            if (animatesEntrance && !reduced) {
                cardOpacity.snapTo(0f); cardOffset.snapTo(1f); scrimOpacity.snapTo(0f)
                launch { scrimOpacity.animateTo(1f, tween(BookclubMotion.baseMillis, easing = BookclubMotion.pressEasing)) }
                launch { cardOpacity.animateTo(1f, tween(BookclubMotion.baseMillis, easing = BookclubMotion.pressEasing)) }
                launch { cardOffset.animateTo(0f, tween(BookclubMotion.baseMillis, easing = BookclubMotion.pressEasing)) }
            } else {
                cardOpacity.snapTo(1f); cardOffset.snapTo(0f); scrimOpacity.snapTo(1f)
            }
        } else if (displayedItems.isNotEmpty() && pager.currentPage != boundedIndex) {
            pager.scrollToPage(boundedIndex)
        }
    }
    LaunchedEffect(displayedItems.map { it.id }, boundedIndex) {
        pageHeights.keys.retainAll(displayedItems.map { it.id }.toSet())
        if (isCurrentSession()) displayedItems.getOrNull(boundedIndex)?.let { currentPageAppeared?.invoke(it.id) }
    }
    LaunchedEffect(reduced) {
        if (reduced) { cardOpacity.snapTo(1f); cardOffset.snapTo(0f); scrimOpacity.snapTo(1f) }
    }
    Dialog(onDismissRequest = { requestDismissal(Dismissal.Done) },
        properties = DialogProperties(dismissOnClickOutside = false, usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false)) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect { window?.setDimAmount(0f) }
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim.copy(
                alpha = BookclubLayout.sheetScrimAlpha * scrimOpacity.value))
                .clickable(enabled = !hasRequestedDismissal, role = Role.Button,
                    onClickLabel = copy.text("badgeClose")) { requestDismissal(Dismissal.Done) }
                .semantics {
                    contentDescription = copy.text("badgeClose")
                    if (hasRequestedDismissal) invisibleToUser()
                })
            BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(Modifier.widthIn(max = BookclubBadgeMetric.awardMaxWidth).fillMaxWidth()
                    .alpha(cardOpacity.value).offset(y = BookclubSpace.s2 * cardOffset.value)
                    .verticalScroll(rememberScrollState()).heightIn(min = maxHeight)
                    .padding(horizontal = BookclubSpace.pageHorizontalInset),
                    verticalArrangement = Arrangement.Center) {
                    Spacer(Modifier.height(BookclubSpace.pageSection))
                    BookclubCard(contentPadding = 0.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
                            // No overscroll: the pager stops at the first and last award instead of stretching.
                            if (displayedItems.isNotEmpty()) HorizontalPager(state = pager, overscrollEffect = null,
                                modifier = Modifier.height(if (pagerHeight > 0.dp) pagerHeight else initialPagerHeight),
                                verticalAlignment = Alignment.Top) { index ->
                                Box(Modifier.fillMaxWidth().wrapContentHeight(unbounded = true)
                                    .onSizeChanged { measured ->
                                        pageHeights[displayedItems[index].id] = with(density) { measured.height.toDp() }
                                    }) {
                                    BadgeAwardPage(displayedItems[index], copy, animatesEntrance && index == boundedIndex)
                                }
                            }
                            Column(Modifier.padding(start = BookclubSpace.pageHorizontalInset, end = BookclubSpace.pageHorizontalInset,
                                bottom = BookclubSpace.pageSection),
                                verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
                                // A swipeable carousel reads its position from dots, the same marker the Home
                                // carousels use; TalkBack keeps the "Badge 1 of 3" sentence and can scroll pages.
                                if (displayedItems.size > 1) Row(Modifier.fillMaxWidth()
                                    .clearAndSetSemantics {
                                        contentDescription = copy.text("badgeAwardPage", parameters = mapOf(
                                            "page" to (boundedIndex + 1).toString(), "total" to displayedItems.size.toString()))
                                        horizontalScrollAxisRange = ScrollAxisRange({ boundedIndex.toFloat() },
                                            { displayedItems.lastIndex.toFloat() })
                                        scrollBy { x, _ ->
                                            val target = boundedIndex + if (x > 0) 1 else if (x < 0) -1 else 0
                                            if (target != boundedIndex && target in displayedItems.indices) {
                                                animationScope.launch { pager.animateScrollToPage(target) }
                                            }
                                            x != 0f
                                        }
                                    },
                                    horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro, Alignment.CenterHorizontally),
                                    verticalAlignment = Alignment.CenterVertically) {
                                    repeat(displayedItems.size) { index ->
                                        Box(Modifier.size(BookclubCoverMetric.compactTitleInset).background(
                                            color = if (index == boundedIndex) BookclubThemeValues.colors.onSurface
                                            else BookclubThemeValues.colors.onSurfaceVariant.copy(
                                                alpha = BookclubEmphasis.homeCarouselInactiveDotOpacity),
                                            shape = CircleShape))
                                    }
                                }
                                // One emphasized action: browsing the collection is the invitation; Done stays quiet beside it.
                                Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                                    BookclubButton(copy.text("badgeAwardDone"), { requestDismissal(Dismissal.Done) },
                                        Modifier.weight(1f), variant = BookclubButtonVariant.Ghost)
                                    BookclubButton(copy.text("badgeAwardViewAll"), { requestDismissal(Dismissal.ViewAll) },
                                        Modifier.weight(1f))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(BookclubSpace.pageSection))
                }
            }
        }
    }
}

@Composable
internal fun BadgeAwardModal(item: BadgeDefinition, copy: BookclubCopy, animatesEntrance: Boolean = true) =
    BadgeAwardModal(items = listOf(item), copy = copy, animatesEntrance = animatesEntrance)
