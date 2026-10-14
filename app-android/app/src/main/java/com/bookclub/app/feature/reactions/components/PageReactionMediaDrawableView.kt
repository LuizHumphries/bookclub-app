@file:Suppress("DEPRECATION")

package com.bookclub.app.feature.reactions.components

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Movie
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.SystemClock
import android.util.AttributeSet
import android.view.View
import com.bookclub.app.feature.reactions.models.PageReactionDecodedMedia
import com.bookclub.app.feature.reactions.models.maybeStartOrStopAnimatedImageDrawable
import com.bookclub.app.feature.reactions.models.startAnimatedImageDrawable
import com.bookclub.app.feature.reactions.models.stopAnimatedImageDrawable
import kotlin.math.ceil
import kotlin.math.min

/** A tiny framework view keeps GIF timing and animation lifecycle outside Compose recomposition. */
@Suppress("DEPRECATION")
internal class PageReactionMediaDrawableView @JvmOverloads constructor(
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
