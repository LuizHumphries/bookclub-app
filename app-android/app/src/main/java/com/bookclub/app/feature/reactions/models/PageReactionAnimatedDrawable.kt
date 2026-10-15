@file:Suppress("DEPRECATION")

package com.bookclub.app.feature.reactions.models

import android.animation.ValueAnimator
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import androidx.annotation.RequiresApi

@RequiresApi(28)
internal fun releaseAnimatedImageDrawable(drawable: Drawable?) {
    (drawable as? AnimatedImageDrawable)?.let {
        it.stop()
        it.callback = null
    }
}

@RequiresApi(28)
internal fun maybeStartOrStopAnimatedImageDrawable(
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
internal fun startAnimatedImageDrawable(drawable: Drawable?, callback: Drawable.Callback) {
    val animated = drawable as? AnimatedImageDrawable ?: return
    animated.callback = callback
    animated.start()
}

@RequiresApi(28)
internal fun stopAnimatedImageDrawable(drawable: Drawable?) {
    val animated = drawable as? AnimatedImageDrawable ?: return
    releaseAnimatedImageDrawable(animated)
}
