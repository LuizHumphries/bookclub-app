package com.bookclub.app.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.LruCache
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import java.io.File
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

@Composable
internal fun rememberBookclubBitmap(reference: String?, identity: String? = reference): Bitmap? {
    // produceState restarts its producer when the key changes, but its value can
    // survive until that producer gets its first turn. Tag the value with the
    // request identity so a completed bitmap for the previous URL is never rendered in
    // the new slot. Resolve a cached replacement synchronously for re-entry.
    val cached = remember(identity) { identity?.let { BookclubBitmapCache.image(it) } }
    val result by produceState<BookclubBitmapResult>(
        initialValue = BookclubBitmapResult(identity, cached),
        key1 = identity,
    ) {
        val currentReference = reference ?: return@produceState
        val currentIdentity = identity
        value = BookclubBitmapResult(currentIdentity, cached)
        val cachedAtLoad = currentIdentity?.let { BookclubBitmapCache.image(it) }
        cachedAtLoad?.let {
            value = BookclubBitmapResult(currentIdentity, it)
            return@produceState
        }

        val loaded = loadBitmap(currentReference)
        if (!isActive || loaded == null) return@produceState
        currentIdentity?.let { BookclubBitmapCache.insert(it, loaded) }
        value = BookclubBitmapResult(currentIdentity, loaded)
    }
    return if (result.identity == identity) result.bitmap else cached
}

private data class BookclubBitmapResult(val identity: String?, val bitmap: Bitmap?)

/**
 * Keeps artwork available on the first composition after navigation. The caller's identity is
 * the key so local profile files can be cached for re-entry while a changed server reference
 * still creates a new entry and reads the replaced file.
 */
internal object BookclubBitmapCache {
    private val storage = object : LruCache<String, Bitmap>(8 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun image(identity: String): Bitmap? {
        return storage.get(identity)
    }

    fun insert(identity: String, bitmap: Bitmap) {
        storage.put(identity, bitmap)
    }
}

private suspend fun loadBitmap(reference: String): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        when {
            reference.startsWith("data:image/") -> {
                val bytes = Base64.decode(reference.substringAfter(','), Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
            reference.startsWith("http://") || reference.startsWith("https://") ->
                URL(reference.replaceFirst("http://", "https://")).openStream().use(BitmapFactory::decodeStream)
            reference.startsWith("/v1/clubs/") -> null
            else -> BitmapFactory.decodeFile(File(reference).absolutePath)
        }
    }.getOrNull()
}
