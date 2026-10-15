@file:Suppress("DEPRECATION")

package com.bookclub.app.feature.reactions.models

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Movie
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.size
import java.nio.ByteBuffer
import kotlin.math.max

internal const val PAGE_REACTION_MEDIA_MAX_BYTES = 1_000_000

private const val PAGE_REACTION_MEDIA_MAX_DECODE_DIMENSION = 2048

private const val PAGE_REACTION_MEDIA_MAX_GIF_DIMENSION = 4096

internal fun PageReactionMediaSource.loadKey(): String = when (this) {
    is PageReactionMediaSource.Picked ->
        "picked:${System.identityHashCode(bytes)}:${bytes.size}:$isGif"

    is PageReactionMediaSource.Protected -> "protected:${target.stableKey}:$isGif"
}

internal fun decodePageReactionMedia(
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
