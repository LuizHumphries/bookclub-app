package com.bookclub.app.core.settings

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.File

class ProfileImageException(message: String) : Exception(message)

/** Android mirror of iOS ProfileImageStore and imageReference(_:). */
class ProfileImageStore(context: Context) {
    private val file = File(context.filesDir, "profile-image.jpg")

    fun currentPath(): String? = file.takeIf(File::isFile)?.absolutePath

    fun portableReference(data: ByteArray): String {
        val image = BitmapFactory.decodeByteArray(data, 0, data.size)
            ?: throw ProfileImageException("unreadable")
        try {
            for (side in intArrayOf(64, 48, 32)) {
                val square = image.squareThumbnail(side)
                try {
                    for (quality in intArrayOf(55, 35, 20)) {
                        val bytes = square.jpeg(quality)
                        val reference = "data:image/jpeg;base64," +
                            Base64.encodeToString(bytes, Base64.NO_WRAP)
                        if (reference.toByteArray(Charsets.UTF_8).size <= 1_900) return reference
                    }
                } finally {
                    if (square !== image) square.recycle()
                }
            }
        } finally {
            image.recycle()
        }
        throw ProfileImageException("tooLarge")
    }

    fun storeThumbnail(data: ByteArray): String {
        val image = BitmapFactory.decodeByteArray(data, 0, data.size)
            ?: throw ProfileImageException("unreadable")
        val square = image.squareThumbnail(512)
        try {
            val bytes = square.jpeg(85)
            val temporary = File(file.parentFile, file.name + ".tmp")
            temporary.outputStream().use { it.write(bytes) }
            check(temporary.renameTo(file) || runCatching {
                temporary.copyTo(file, overwrite = true)
                temporary.delete()
                true
            }.getOrDefault(false))
            return file.absolutePath
        } finally {
            if (square !== image) square.recycle()
            image.recycle()
        }
    }

    fun clear() {
        file.delete()
    }

    private fun Bitmap.squareThumbnail(maxSide: Int): Bitmap {
        val sourceSide = minOf(width, height)
        val left = (width - sourceSide) / 2
        val top = (height - sourceSide) / 2
        val cropped = Bitmap.createBitmap(this, left, top, sourceSide, sourceSide)
        val side = minOf(maxSide, sourceSide)
        if (cropped.width == side) return cropped
        val scaled = Bitmap.createScaledBitmap(cropped, side, side, true)
        cropped.recycle()
        return scaled
    }

    private fun Bitmap.jpeg(quality: Int): ByteArray = ByteArrayOutputStream().use { output ->
        check(compress(Bitmap.CompressFormat.JPEG, quality, output))
        output.toByteArray()
    }
}
