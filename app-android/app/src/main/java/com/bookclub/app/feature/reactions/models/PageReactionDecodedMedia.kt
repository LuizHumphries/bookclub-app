@file:Suppress("DEPRECATION")

package com.bookclub.app.feature.reactions.models

import android.graphics.Movie
import android.graphics.drawable.Drawable
import android.os.Build

@Suppress("DEPRECATION")
internal class PageReactionDecodedMedia(
    val drawable: Drawable? = null,
    val movie: Movie? = null,
) {
    fun release() {
        if (Build.VERSION.SDK_INT >= 28) releaseAnimatedImageDrawable(drawable)
    }
}
