@file:Suppress("DEPRECATION")

package com.bookclub.app.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Movie
import android.graphics.Rect
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.SystemClock
import android.util.AttributeSet
import android.view.View
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import androidx.compose.foundation.shape.RoundedCornerShape
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

/** The stable identity used by a protected media request. Include the original page start. */
internal data class PageReactionMediaTarget(
    val targetKey: String,
    val reactionId: String,
) {
    val stableKey: String
        get() = "$targetKey:$reactionId"
}

/** Page reaction media is either already-picked bytes or bytes returned by the protected API. */
internal sealed interface PageReactionMediaSource {
    val isGif: Boolean

    data class Picked(
        val bytes: ByteArray,
        override val isGif: Boolean,
    ) : PageReactionMediaSource

    /** [load] must use the authenticated PageReaction media transport for [target]. */
    data class Protected(
        val target: PageReactionMediaTarget,
        override val isGif: Boolean,
        val load: suspend (PageReactionMediaTarget) -> ByteArray?,
    ) : PageReactionMediaSource
}

private const val PAGE_REACTION_MEDIA_MAX_BYTES = 1_000_000
private const val PAGE_REACTION_MEDIA_MAX_DECODE_DIMENSION = 2048
private const val PAGE_REACTION_MEDIA_MAX_GIF_DIMENSION = 4096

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

private fun PageReactionMediaSource.loadKey(): String = when (this) {
    is PageReactionMediaSource.Picked ->
        "picked:${System.identityHashCode(bytes)}:${bytes.size}:$isGif"

    is PageReactionMediaSource.Protected -> "protected:${target.stableKey}:$isGif"
}

private sealed interface PageReactionMediaState {
    data object Loading : PageReactionMediaState
    data object Failure : PageReactionMediaState
    data class Ready(val media: PageReactionDecodedMedia) : PageReactionMediaState
}

@Composable
private fun PageReactionMediaMessage(
    copy: String,
    modifier: Modifier,
    showProgress: Boolean,
    retryCopy: String? = null,
    onRetry: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.padding(BookclubSpace.s2),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (showProgress) {
            CircularProgressIndicator(modifier = Modifier.size(BookclubSpace.s4))
        }
        if (copy.isNotBlank()) Text(copy, style = BookclubThemeValues.type.bodyMedium)
        if (retryCopy != null && onRetry != null) {
            Button(
                onClick = onRetry,
                modifier = Modifier.heightIn(min = BookclubSpace.minimumTouchTarget),
            ) {
                Text(retryCopy)
            }
        }
    }
}

@Suppress("DEPRECATION")
private class PageReactionDecodedMedia(
    val drawable: Drawable? = null,
    val movie: Movie? = null,
) {
    fun release() {
        if (Build.VERSION.SDK_INT >= 28) releaseAnimatedImageDrawable(drawable)
    }
}

private fun decodePageReactionMedia(
    context: Context,
    bytes: ByteArray,
    isGif: Boolean,
): PageReactionDecodedMedia? {
    if (bytes.isEmpty() || bytes.size > PAGE_REACTION_MEDIA_MAX_BYTES) return null
    if (isGif && Build.VERSION.SDK_INT < 28) {
        return decodeGifMovie(bytes)?.let { PageReactionDecodedMedia(movie = it) }
    }
    if (Build.VERSION.SDK_INT >= 28) {
        val decoded = decodeWithImageDecoder(bytes, isGif)
        if (decoded != null) return decoded
    }
    if (isGif) return decodeGifMovie(bytes)?.let { PageReactionDecodedMedia(movie = it) }
    return decodeBitmapDrawable(context, bytes)?.let { PageReactionDecodedMedia(drawable = it) }
}

@RequiresApi(28)
private fun decodeWithImageDecoder(
    bytes: ByteArray,
    isGif: Boolean,
): PageReactionDecodedMedia? = runCatching {
    val source = android.graphics.ImageDecoder.createSource(ByteBuffer.wrap(bytes))
    val drawable = android.graphics.ImageDecoder.decodeDrawable(source) { decoder, info, _ ->
        val width = info.size.width
        val height = info.size.height
        val largestSide = max(width, height)
        if (largestSide > PAGE_REACTION_MEDIA_MAX_DECODE_DIMENSION) {
            val scale = PAGE_REACTION_MEDIA_MAX_DECODE_DIMENSION.toFloat() / largestSide
            decoder.setTargetSize(
                (width * scale).toInt().coerceAtLeast(1),
                (height * scale).toInt().coerceAtLeast(1),
            )
        }
        decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
    }
    if (isGif && drawable !is AnimatedImageDrawable) {
        drawable.callback = null
        null
    } else {
        PageReactionDecodedMedia(drawable = drawable)
    }
}.getOrNull()

@Suppress("DEPRECATION")
private fun decodeGifMovie(bytes: ByteArray): Movie? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (
        bounds.outWidth <= 0 ||
        bounds.outHeight <= 0 ||
        max(bounds.outWidth, bounds.outHeight) > PAGE_REACTION_MEDIA_MAX_GIF_DIMENSION
    ) {
        return@runCatching null
    }
    Movie.decodeByteArray(bytes, 0, bytes.size)
}.getOrNull()?.takeIf {
    it.width() > 0 &&
        it.height() > 0 &&
        max(it.width(), it.height()) <= PAGE_REACTION_MEDIA_MAX_GIF_DIMENSION
}

private fun decodeBitmapDrawable(context: Context, bytes: ByteArray): BitmapDrawable? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
    var sampleSize = 1
    while (max(bounds.outWidth, bounds.outHeight) / sampleSize > PAGE_REACTION_MEDIA_MAX_DECODE_DIMENSION) {
        sampleSize *= 2
    }
    val options = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.let {
        BitmapDrawable(context.resources, it)
    }
}.getOrNull()

/** A tiny framework view keeps GIF timing and animation lifecycle outside Compose recomposition. */
@Suppress("DEPRECATION")
private class PageReactionMediaDrawableView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {
    private var media: PageReactionDecodedMedia? = null
    private var maxHeightPx: Int = Int.MAX_VALUE
    private var movieStartTime: Long = 0L
    private var movieAnimating: Boolean = false

    init {
        setBackgroundColor(Color.TRANSPARENT)
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
    }

    fun setMaxHeight(maxHeight: Int) {
        if (maxHeightPx != maxHeight) {
            maxHeightPx = maxHeight
            requestLayout()
        }
    }

    fun setMedia(next: PageReactionDecodedMedia) {
        if (media === next) return
        stopAnimations()
        media?.release()
        media = next
        startAnimationsIfAllowed()
        requestLayout()
        invalidate()
    }

    fun release() {
        stopAnimations()
        media?.release()
        media = null
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val current = media
        val intrinsicWidth = current?.drawable?.intrinsicWidth?.takeIf { it > 0 }
            ?: current?.movie?.width()?.takeIf { it > 0 }
            ?: 1
        val intrinsicHeight = current?.drawable?.intrinsicHeight?.takeIf { it > 0 }
            ?: current?.movie?.height()?.takeIf { it > 0 }
            ?: 1
        val width = when (MeasureSpec.getMode(widthMeasureSpec)) {
            MeasureSpec.EXACTLY, MeasureSpec.AT_MOST -> MeasureSpec.getSize(widthMeasureSpec)
            else -> intrinsicWidth
        }.coerceAtLeast(1)
        val desiredHeight = ceil(width.toDouble() * intrinsicHeight / intrinsicWidth)
            .toInt()
            .coerceIn(1, maxHeightPx)
        val height = resolveSize(desiredHeight, heightMeasureSpec).coerceAtMost(maxHeightPx)
        setMeasuredDimension(width, height)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) return
        val current = media ?: return
        current.movie?.let { drawMovie(canvas, it) } ?: current.drawable?.let { drawDrawable(canvas, it) }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        startAnimationsIfAllowed()
    }

    override fun onDetachedFromWindow() {
        stopAnimations()
        super.onDetachedFromWindow()
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        if (visibility == VISIBLE) startAnimationsIfAllowed() else stopAnimations()
    }

    override fun verifyDrawable(who: Drawable): Boolean =
        who === media?.drawable || super.verifyDrawable(who)

    private fun drawDrawable(canvas: Canvas, drawable: Drawable) {
        if (Build.VERSION.SDK_INT >= 28) {
            maybeStartOrStopAnimatedImageDrawable(
                drawable,
                this,
                isAttachedToWindow,
                visibility == VISIBLE,
            )
        }
        val bounds = centeredBounds(
            drawable.intrinsicWidth.takeIf { it > 0 } ?: width,
            drawable.intrinsicHeight.takeIf { it > 0 } ?: height,
        )
        drawable.bounds = bounds
        drawable.draw(canvas)
    }

    private fun drawMovie(canvas: Canvas, movie: Movie) {
        if (!ValueAnimator.areAnimatorsEnabled()) {
            movieAnimating = false
        } else if (!movieAnimating && isAttachedToWindow && visibility == VISIBLE) {
            movieAnimating = true
            movieStartTime = SystemClock.uptimeMillis()
        }
        val duration = movie.duration().takeIf { it > 0 } ?: 1_000
        val time = if (movieAnimating) {
            ((SystemClock.uptimeMillis() - movieStartTime) % duration).toInt()
        } else {
            0
        }
        movie.setTime(time)
        val scale = min(width.toFloat() / movie.width(), height.toFloat() / movie.height())
            .coerceAtLeast(0f)
        val drawnWidth = movie.width() * scale
        val drawnHeight = movie.height() * scale
        canvas.save()
        canvas.translate((width - drawnWidth) / 2f, (height - drawnHeight) / 2f)
        canvas.scale(scale, scale)
        movie.draw(canvas, 0f, 0f)
        canvas.restore()
        if (movieAnimating) postInvalidateOnAnimation()
    }

    private fun centeredBounds(sourceWidth: Int, sourceHeight: Int): Rect {
        val scale = min(width.toFloat() / sourceWidth, height.toFloat() / sourceHeight)
            .coerceAtLeast(0f)
        val drawnWidth = (sourceWidth * scale).toInt()
        val drawnHeight = (sourceHeight * scale).toInt()
        val left = (width - drawnWidth) / 2
        val top = (height - drawnHeight) / 2
        return Rect(left, top, left + drawnWidth, top + drawnHeight)
    }

    private fun startAnimationsIfAllowed() {
        if (!isAttachedToWindow || visibility != VISIBLE || !ValueAnimator.areAnimatorsEnabled()) {
            stopAnimations()
            return
        }
        if (Build.VERSION.SDK_INT >= 28) startAnimatedImageDrawable(media?.drawable, this)
        if (media?.movie != null) {
            movieAnimating = true
            movieStartTime = SystemClock.uptimeMillis()
            postInvalidateOnAnimation()
        }
    }

    private fun stopAnimations() {
        if (Build.VERSION.SDK_INT >= 28) stopAnimatedImageDrawable(media?.drawable)
        movieAnimating = false
    }
}

@RequiresApi(28)
private fun releaseAnimatedImageDrawable(drawable: Drawable?) {
    (drawable as? AnimatedImageDrawable)?.let {
        it.stop()
        it.callback = null
    }
}

@RequiresApi(28)
private fun maybeStartOrStopAnimatedImageDrawable(
    drawable: Drawable,
    callback: Drawable.Callback,
    isAttached: Boolean,
    isVisible: Boolean,
) {
    val animated = drawable as? AnimatedImageDrawable ?: return
    if (ValueAnimator.areAnimatorsEnabled() && isAttached && isVisible) {
        animated.callback = callback
        if (!animated.isRunning) animated.start()
    } else if (!ValueAnimator.areAnimatorsEnabled()) {
        releaseAnimatedImageDrawable(animated)
    }
}

@RequiresApi(28)
private fun startAnimatedImageDrawable(drawable: Drawable?, callback: Drawable.Callback) {
    val animated = drawable as? AnimatedImageDrawable ?: return
    animated.callback = callback
    animated.start()
}

@RequiresApi(28)
private fun stopAnimatedImageDrawable(drawable: Drawable?) {
    val animated = drawable as? AnimatedImageDrawable ?: return
    releaseAnimatedImageDrawable(animated)
}
