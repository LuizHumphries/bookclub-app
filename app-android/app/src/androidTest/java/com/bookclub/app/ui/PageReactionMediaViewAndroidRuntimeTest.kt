package com.bookclub.app.ui

import android.animation.ValueAnimator
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.View
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bookclub.app.MainActivity
import com.bookclub.app.core.product.library.matches
import com.bookclub.app.feature.reactions.components.PageReactionMediaView
import com.bookclub.app.feature.reactions.models.PageReactionMediaSource
import com.bookclub.app.feature.reactions.models.PageReactionMediaTarget
import com.bookclub.app.ui.theme.BookclubTheme
import java.util.concurrent.CompletableFuture
import java.util.concurrent.atomic.AtomicBoolean
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PageReactionMediaViewAndroidRuntimeTest {
    @Test
    fun pickedBytesRenderWithoutNetworkOrPlaceholder() {
        val rendered = launch(
            PageReactionMediaSource.Picked(
                bytes = solidPng(Color.RED),
                isGif = false,
            ),
        )
        try {
            awaitPixel(rendered) { pixel ->
                Color.red(pixel) > 220 && Color.green(pixel) < 80 && Color.blue(pixel) < 80
            }
        } finally {
            rendered.close()
        }
    }

    @Test
    fun cancelledProtectedLoadCannotReplaceTheNewerReaction() {
        val firstResult = CompletableFuture<ByteArray?>()
        val secondResult = CompletableFuture<ByteArray?>()
        val firstStarted = AtomicBoolean(false)
        val source = mutableStateOf<PageReactionMediaSource>(
            PageReactionMediaSource.Protected(
                target = PageReactionMediaTarget("user-book:old:page:10", "reaction-old"),
                isGif = false,
                load = {
                    firstStarted.set(true)
                    firstResult.get()
                },
            ),
        )
        val rendered = launch(source)
        try {
            awaitCondition { firstStarted.get() }
            rendered.scenario.onActivity {
                source.value = PageReactionMediaSource.Protected(
                    target = PageReactionMediaTarget("user-book:new:page:11", "reaction-new"),
                    isGif = false,
                    load = { secondResult.get() },
                )
            }
            secondResult.complete(solidPng(Color.GREEN))
            awaitPixel(rendered) { pixel ->
                Color.green(pixel) > 180 && Color.red(pixel) < 100 && Color.blue(pixel) < 100
            }

            firstResult.complete(solidPng(Color.RED))
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()
            Thread.sleep(100)
            val pixel = rendered.centerPixel()
            assertTrue(
                "stale protected response replaced the current reaction",
                Color.green(pixel) > 180 && Color.red(pixel) < 100 && Color.blue(pixel) < 100,
            )
        } finally {
            firstResult.complete(null)
            secondResult.complete(null)
            rendered.close()
        }
    }

    @Test
    fun animatedGifAdvancesThroughAFullFrameCycleWhenAnimationsAreEnabled() {
        if (!ValueAnimator.areAnimatorsEnabled()) return
        val rendered = launch(
            PageReactionMediaSource.Picked(
                bytes = twoFrameGif(),
                isGif = true,
            ),
        )
        try {
            val firstFrame = awaitFrame(rendered)
            awaitCondition {
                val frame = rendered.centerPixel()
                frame != firstFrame && isRedOrGreen(frame)
            }
        } finally {
            rendered.close()
        }
    }

    private fun launch(source: PageReactionMediaSource): Rendered {
        val state = mutableStateOf(source)
        return launch(state)
    }

    private fun launch(source: androidx.compose.runtime.MutableState<PageReactionMediaSource>): Rendered {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        scenario.onActivity { activity ->
            activity.setContent {
                BookclubTheme {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        PageReactionMediaView(
                            source = source.value,
                            altText = "Reaction image",
                            loadingCopy = "Loading",
                            errorCopy = "Unable to load",
                            retryCopy = "Retry",
                        )
                    }
                }
            }
        }
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
        return Rendered(scenario)
    }

    private fun awaitPixel(rendered: Rendered, matches: (Int) -> Boolean) {
        awaitCondition {
            val pixel = rendered.centerPixel()
            matches(pixel)
        }
    }

    private fun awaitFrame(rendered: Rendered): Int {
        var frame = Color.TRANSPARENT
        awaitCondition {
            frame = rendered.centerPixel()
            isRedOrGreen(frame)
        }
        return frame
    }

    private fun isRedOrGreen(pixel: Int): Boolean =
        (Color.red(pixel) > 180 && Color.green(pixel) < 100 && Color.blue(pixel) < 100) ||
            (Color.green(pixel) > 150 && Color.red(pixel) < 100 && Color.blue(pixel) < 100)

    private fun awaitCondition(condition: () -> Boolean) {
        repeat(100) {
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()
            if (condition()) return
            Thread.sleep(50)
        }
        assertTrue("condition did not become true", condition())
    }

    private fun solidPng(color: Int): ByteArray {
        val bitmap = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        return try {
            bitmap.eraseColor(color)
            java.io.ByteArrayOutputStream().use { output ->
                assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output))
                output.toByteArray()
            }
        } finally {
            bitmap.recycle()
        }
    }

    /** A 1x1 looping GIF with two 200ms frames: red, then green. */
    private fun twoFrameGif(): ByteArray = byteArrayOf(
        0x47, 0x49, 0x46, 0x38, 0x39, 0x61,
        0x01, 0x00, 0x01, 0x00, 0x80.toByte(), 0x00, 0x00,
        0xFF.toByte(), 0x00, 0x00,
        0x00, 0xFF.toByte(), 0x00,
        0x21, 0xFF.toByte(), 0x0B,
        0x4E, 0x45, 0x54, 0x53, 0x43, 0x41, 0x50, 0x45, 0x32, 0x2E, 0x30,
        0x03, 0x01, 0x00, 0x00, 0x00,
        0x21, 0xF9.toByte(), 0x04, 0x00, 0x14, 0x00, 0x00, 0x00,
        0x2C, 0x00, 0x00, 0x00, 0x00, 0x01, 0x00, 0x01, 0x00, 0x00,
        0x02, 0x02, 0x44, 0x01, 0x00,
        0x21, 0xF9.toByte(), 0x04, 0x00, 0x14, 0x00, 0x00, 0x00,
        0x2C, 0x00, 0x00, 0x00, 0x00, 0x01, 0x00, 0x01, 0x00, 0x00,
        0x02, 0x02, 0x4C, 0x01, 0x00,
        0x3B,
    )

    private class Rendered(val scenario: ActivityScenario<MainActivity>) {
        fun centerPixel(): Int {
            var pixel = Color.TRANSPARENT
            scenario.onActivity { activity ->
                val content = activity.findViewById<View>(android.R.id.content)
                if (content.width <= 0 || content.height <= 0) {
                    pixel = Color.TRANSPARENT
                    return@onActivity
                }
                val bitmap = Bitmap.createBitmap(content.width, content.height, Bitmap.Config.ARGB_8888)
                try {
                    content.draw(Canvas(bitmap))
                    pixel = bitmap.getPixel(bitmap.width / 2, bitmap.height / 2)
                } finally {
                    bitmap.recycle()
                }
            }
            return pixel
        }

        fun close() {
            scenario.close()
        }
    }
}
