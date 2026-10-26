package com.bookclub.app.feature.badges

import com.bookclub.app.feature.badges.models.*

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.badges.models.BadgeDefinition
import com.bookclub.app.feature.badges.models.BadgeFamilyProgress
import com.bookclub.app.ui.theme.BookclubBadgeMetric
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubMotion
import com.bookclub.app.ui.theme.BookclubSpace
import kotlinx.coroutines.delay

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
