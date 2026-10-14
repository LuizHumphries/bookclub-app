package com.bookclub.app.feature.reactions.models

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.layout.size
import androidx.compose.ui.semantics.selected
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun beginPageReactionMediaImport(
    context: Context,
    uri: Uri,
    requestedKind: PageReactionMediaKind,
    copy: ProductCopy,
    language: ProductLanguage,
    generation: Int,
    currentGeneration: () -> Int,
    setGeneration: (Int) -> Unit,
    currentJob: () -> Job?,
    setJob: (Job?) -> Unit,
    scope: kotlinx.coroutines.CoroutineScope,
    setMedia: (PickedPageReactionMedia?) -> Unit,
    setError: (String?) -> Unit,
    setLoading: (Boolean) -> Unit,
    clearText: () -> Unit,
) {
    currentJob()?.cancel()
    setGeneration(generation)
    setMedia(null)
    setError(null)
    setLoading(true)
    clearText()
    val job = scope.launch {
        val result = withContext(Dispatchers.IO) {
            runCatching { loadPageReactionMedia(context, uri, requestedKind) }
        }
        if (currentGeneration() != generation) return@launch
        setLoading(false)
        setJob(null)
        result.onSuccess {
            setMedia(it)
        }.onFailure { error ->
            setError(
                if (error is PageReactionMediaTooLargeException) {
                    copy.text("reactionsMediaTooLarge", language)
                } else {
                    copy.text("reactionsMediaLoadFailed", language)
                },
            )
        }
    }
    setJob(job)
}

internal fun loadPageReactionMedia(
    context: Context,
    uri: Uri,
    requestedKind: PageReactionMediaKind,
): PickedPageReactionMedia {
    val resolver = context.contentResolver
    val detectedMime = resolver.getType(uri)?.lowercase()
    val declaredGif = detectedMime == "image/gif" ||
        uri.toString().substringBefore('?').lowercase().endsWith(".gif")
    // Inspect a small prefix first so a GIF is always read with the strict upload bound. Static
    // photos get a larger, still bounded source allowance because HEIC/camera images commonly
    // need normalization before the final 1 MB payload guard.
    val prefix = resolver.openInputStream(uri)?.use { it.readPrefix(PAGE_REACTION_GIF_SIGNATURE_SIZE) }
        ?: error("media stream unavailable")
    val isGif = declaredGif || hasGifSignature(prefix)
    if (requestedKind == PageReactionMediaKind.Gif && !isGif) {
        error("selected GIF is not a GIF")
    }
    val rawLimit = if (isGif) {
        PAGE_REACTION_MAX_MEDIA_BYTES
    } else {
        PAGE_REACTION_MAX_SOURCE_BYTES
    }
    val raw = resolver.openInputStream(uri)?.use { it.readAtMost(rawLimit) }
        ?: error("media stream unavailable")
    if (isGif) {
        if (raw.size > PAGE_REACTION_MAX_MEDIA_BYTES || !hasGifSignature(raw)) {
            if (raw.size > PAGE_REACTION_MAX_MEDIA_BYTES) throw PageReactionMediaTooLargeException()
            error("GIF signature unavailable")
        }
        val preview = decodePageReactionBitmap(raw)
            ?: error("gif preview unavailable")
        return PickedPageReactionMedia(
            kind = PageReactionMediaKind.Gif,
            mimeType = "image/gif",
            bytes = raw,
            preview = preview,
        )
    }

    val preview = decodePageReactionBitmap(raw) ?: error("image preview unavailable")
    val supportedMime = detectedMime in setOf("image/jpeg", "image/png", "image/webp")
    if (supportedMime && raw.size <= PAGE_REACTION_MAX_MEDIA_BYTES) {
        return PickedPageReactionMedia(
            kind = PageReactionMediaKind.Image,
            mimeType = detectedMime!!,
            bytes = raw,
            preview = preview,
        )
    }

    val normalized = boundedPageReactionJpeg(preview) ?: throw PageReactionMediaTooLargeException()
    if (normalized.size > PAGE_REACTION_MAX_MEDIA_BYTES) throw PageReactionMediaTooLargeException()
    return PickedPageReactionMedia(
        kind = PageReactionMediaKind.Image,
        mimeType = "image/jpeg",
        bytes = normalized,
        preview = preview,
    )
}

internal fun decodePageReactionBitmap(raw: ByteArray): Bitmap? = if (Build.VERSION.SDK_INT >= 28) {
    runCatching {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(ByteBuffer.wrap(raw))) { decoder, info, _ ->
            val largestSide = maxOf(info.size.width, info.size.height)
            if (largestSide > PAGE_REACTION_MAX_PREVIEW_DIMENSION) {
                val scale = PAGE_REACTION_MAX_PREVIEW_DIMENSION.toFloat() / largestSide
                decoder.setTargetSize(
                    (info.size.width * scale).toInt().coerceAtLeast(1),
                    (info.size.height * scale).toInt().coerceAtLeast(1),
                )
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    }.getOrNull()
} else {
    runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > PAGE_REACTION_MAX_PREVIEW_DIMENSION) {
            sample *= 2
        }
        BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }.let { options -> BitmapFactory.decodeByteArray(raw, 0, raw.size, options) }
    }.getOrNull()
}

internal fun InputStream.readPrefix(limit: Int): ByteArray {
    val output = ByteArrayOutputStream(limit)
    val buffer = ByteArray(limit)
    val read = read(buffer, 0, limit)
    if (read > 0) output.write(buffer, 0, read)
    return output.toByteArray()
}

/** Reads at most [limit] bytes and includes one extra byte to make overflow observable. */
internal fun InputStream.readAtMost(limit: Int): ByteArray {
    val output = ByteArrayOutputStream(minOf(limit, 64 * 1024))
    val buffer = ByteArray(16 * 1024)
    var total = 0
    while (total <= limit) {
        val requested = minOf(buffer.size, limit + 1 - total)
        if (requested <= 0) break
        val count = read(buffer, 0, requested)
        if (count < 0) break
        if (count == 0) continue
        output.write(buffer, 0, count)
        total += count
    }
    return output.toByteArray()
}

internal fun hasGifSignature(bytes: ByteArray): Boolean =
    bytes.size >= PAGE_REACTION_GIF_SIGNATURE_SIZE &&
        ((bytes[0] == 'G'.code.toByte() && bytes[1] == 'I'.code.toByte() && bytes[2] == 'F'.code.toByte()) &&
            ((bytes[3] == '8'.code.toByte() && bytes[4] == '7'.code.toByte() && bytes[5] == 'a'.code.toByte()) ||
                (bytes[3] == '8'.code.toByte() && bytes[4] == '9'.code.toByte() && bytes[5] == 'a'.code.toByte())))

internal fun boundedPageReactionJpeg(bitmap: Bitmap): ByteArray? {
    val largestSide = maxOf(bitmap.width, bitmap.height)
    val candidate = if (largestSide > PAGE_REACTION_MAX_PREVIEW_DIMENSION) {
        val scale = PAGE_REACTION_MAX_PREVIEW_DIMENSION.toFloat() / largestSide
        Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).toInt().coerceAtLeast(1),
            (bitmap.height * scale).toInt().coerceAtLeast(1),
            true,
        )
    } else {
        bitmap
    }
    val output = ByteArrayOutputStream()
    var quality = 88
    while (quality >= 30) {
        output.reset()
        candidate.compress(Bitmap.CompressFormat.JPEG, quality, output)
        if (output.size() <= PAGE_REACTION_MAX_MEDIA_BYTES) {
            if (candidate !== bitmap) candidate.recycle()
            return output.toByteArray()
        }
        quality -= 8
    }
    if (candidate !== bitmap) candidate.recycle()
    return null
}

internal const val PAGE_REACTION_MAX_MEDIA_BYTES = 1_000_000

internal const val PAGE_REACTION_MAX_SOURCE_BYTES = 32_000_000

internal const val PAGE_REACTION_GIF_SIGNATURE_SIZE = 6

internal const val PAGE_REACTION_MAX_PREVIEW_DIMENSION = 2_048
