package com.bookclub.app.core.settings

import android.graphics.Bitmap
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class ProfileImageStoreAndroidRuntimeTest {
    @Test
    fun clubReferencePreservesOriginalPngBytesAndDimensions() {
        val original = ByteArrayOutputStream().use { output ->
            Bitmap.createBitmap(3, 2, Bitmap.Config.ARGB_8888).apply {
                compress(Bitmap.CompressFormat.PNG, 100, output)
                recycle()
            }
            output.toByteArray()
        }

        val reference = ProfileImageStore(
            ApplicationProvider.getApplicationContext()
        ).clubImageReference(original)
        val decoded = Base64.decode(reference.substringAfter(","), Base64.DEFAULT)
        val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeByteArray(decoded, 0, decoded.size, bounds)

        assertEquals("data:image/png;base64", reference.substringBefore(","))
        assertArrayEquals(original, decoded)
        assertEquals(3, bounds.outWidth)
        assertEquals(2, bounds.outHeight)
    }

    @Test
    fun clubReferenceRejectsOversizedAndUnsupportedSelections() {
        val store = ProfileImageStore(ApplicationProvider.getApplicationContext())

        val tooLarge = try {
            store.clubImageReference(ByteArray(3_000_001))
            false
        } catch (error: ProfileImageException) {
            assertEquals("tooLarge", error.message)
            true
        }
        val unsupported = try {
            store.clubImageReference("not-an-image".toByteArray())
            false
        } catch (error: ProfileImageException) {
            assertEquals("unreadable", error.message)
            true
        }

        assertEquals(true, tooLarge)
        assertEquals(true, unsupported)
    }
}
