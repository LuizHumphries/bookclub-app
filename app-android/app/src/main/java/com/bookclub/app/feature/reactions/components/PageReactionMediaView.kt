@file:Suppress("DEPRECATION")

package com.bookclub.app.feature.reactions.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.viewinterop.AndroidView
import com.bookclub.app.feature.reactions.models.PAGE_REACTION_MEDIA_MAX_BYTES
import com.bookclub.app.feature.reactions.models.PageReactionMediaSource
import com.bookclub.app.feature.reactions.models.PageReactionMediaState
import com.bookclub.app.feature.reactions.models.decodePageReactionMedia
import com.bookclub.app.feature.reactions.models.loadKey
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

/**
 * Displays a page reaction's actual image or GIF bytes.
 *
 * The component deliberately has no URL or generic image-loader input. Protected sources are
 * fetched only by the caller's authenticated, session-fenced loader and are keyed by the stable
 * reaction identity so a late response cannot replace a newer reaction. Strings are supplied by
 * the caller so loading, failure, and retry states stay localized.
 */
@Composable
internal fun PageReactionMediaView(
    source: PageReactionMediaSource,
    altText: String,
    loadingCopy: String,
    errorCopy: String,
    retryCopy: String,
    modifier: Modifier = Modifier,
    maxPreviewHeight: Dp = BookclubSpace.s6 * 6,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val inspectionMode = LocalInspectionMode.current
    val latestSource by rememberUpdatedState(source)
    val sourceKey = remember(source) { source.loadKey() }
    var retryNonce by remember(sourceKey) { mutableIntStateOf(0) }
    var state by remember(sourceKey) {
        mutableStateOf<PageReactionMediaState>(PageReactionMediaState.Loading)
    }
    val loadGeneration = remember { AtomicLong(0L) }
    val maxHeightPx = with(density) { maxPreviewHeight.roundToPx().coerceAtLeast(1) }
    val seededInspectionMedia = if (inspectionMode && source is PageReactionMediaSource.Picked) {
        remember(sourceKey) {
            decodePageReactionMedia(context, source.bytes, source.isGif)
        }
    } else {
        null
    }

    LaunchedEffect(sourceKey, retryNonce) {
        val generation = loadGeneration.incrementAndGet()
        state = PageReactionMediaState.Loading
        val media = try {
            val currentSource = latestSource
            val bytes = withContext(Dispatchers.Default) {
                when (currentSource) {
                    is PageReactionMediaSource.Picked -> currentSource.bytes
                    is PageReactionMediaSource.Protected -> currentSource.load(currentSource.target)
                }
            }
            if (bytes == null || bytes.isEmpty() || bytes.size > PAGE_REACTION_MEDIA_MAX_BYTES) {
                null
            } else {
                withContext(Dispatchers.Default) {
                    decodePageReactionMedia(context, bytes, currentSource.isGif)
                }
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Throwable) {
            null
        }

        if (!currentCoroutineContext().isActive || loadGeneration.get() != generation) {
            media?.release()
            return@LaunchedEffect
        }
        state = media?.let(PageReactionMediaState::Ready) ?: PageReactionMediaState.Failure
    }

    DisposableEffect(Unit) {
        onDispose { loadGeneration.incrementAndGet() }
    }

    val frameModifier = modifier
        .fillMaxWidth()
        .heightIn(min = BookclubSpace.s6 * 3, max = maxPreviewHeight)
        .clip(RoundedCornerShape(BookclubRadius.small))
        .background(BookclubThemeValues.colors.surfaceContainer)

    val visibleState = if (
        seededInspectionMedia != null &&
        latestSource is PageReactionMediaSource.Picked &&
        state === PageReactionMediaState.Loading
    ) {
        PageReactionMediaState.Ready(seededInspectionMedia)
    } else {
        state
    }

    when (val currentState = visibleState) {
        PageReactionMediaState.Loading -> {
            PageReactionMediaMessage(
                copy = loadingCopy,
                modifier = frameModifier.semantics { liveRegion = LiveRegionMode.Polite },
                showProgress = true,
            )
        }

        PageReactionMediaState.Failure -> {
            PageReactionMediaMessage(
                copy = errorCopy,
                modifier = frameModifier.semantics { liveRegion = LiveRegionMode.Polite },
                showProgress = false,
                retryCopy = retryCopy.takeIf(String::isNotBlank),
                onRetry = { retryNonce += 1 },
            )
        }

        is PageReactionMediaState.Ready -> {
            AndroidView(
                factory = { viewContext -> PageReactionMediaDrawableView(viewContext) },
                update = { view ->
                    view.contentDescription = altText.takeIf(String::isNotBlank)
                    view.setMaxHeight(maxHeightPx)
                    view.setMedia(currentState.media)
                },
                onRelease = PageReactionMediaDrawableView::release,
                modifier = frameModifier.semantics {
                    if (altText.isNotBlank()) contentDescription = altText
                },
            )
        }
    }
}
