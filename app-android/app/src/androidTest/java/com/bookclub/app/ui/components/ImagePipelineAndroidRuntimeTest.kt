package com.bookclub.app.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.SystemClock
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bookclub.app.MainActivity
import com.bookclub.app.ui.theme.BookclubTheme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ImagePipelineAndroidRuntimeTest {
    @Test
    fun cachedCoverRendersOnFirstCompositionAndReplacementUrlWinsImmediately() {
        val firstURL = "https://bookclub.invalid/runtime-first-cover.png"
        val secondURL = "https://bookclub.invalid/runtime-second-cover.png"
        val firstBitmap = solidBitmap(0xFF20C64A.toInt())
        val secondBitmap = solidBitmap(0xFF2447E0.toInt())
        BookclubBitmapCache.insert(firstURL, firstBitmap)
        BookclubBitmapCache.insert(secondURL, secondBitmap)
        val reference = mutableStateOf(firstURL)
        val emissions = mutableListOf<Bitmap?>()

        val rendered = launchCompose {
            val bitmap = rememberBookclubBitmap(reference.value)
            SideEffect {
                synchronized(emissions) { emissions += bitmap }
            }
        }
        try {
            assertSame(firstBitmap, awaitFirstEmission(emissions, 0))

            val replacementStart = emissionCount(emissions)
            rendered.scenario.onActivity { reference.value = secondURL }
            assertSame(secondBitmap, awaitFirstEmission(emissions, replacementStart))
        } finally {
            rendered.scenario.close()
        }
    }

    private fun awaitDominant(rendered: RenderedCompose, expected: DominantChannel) {
        repeat(100) {
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()
            if (dominantChannel(rendered.snapshot()) == expected) return
            SystemClock.sleep(50)
        }
        assertEquals(expected, dominantChannel(rendered.snapshot()))
    }

    private fun awaitFirstEmission(emissions: MutableList<Bitmap?>, startCount: Int): Bitmap? {
        repeat(100) {
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()
            synchronized(emissions) {
                if (emissions.size > startCount) return emissions[startCount]
            }
            SystemClock.sleep(50)
        }
        synchronized(emissions) {
            assertTrue("Expected a Compose emission after index $startCount", emissions.size > startCount)
            return emissions[startCount]
        }
    }

    private fun awaitFirstNonNullEmission(emissions: MutableList<Bitmap?>, startCount: Int): Bitmap? {
        repeat(100) {
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()
            synchronized(emissions) {
                val first = emissions.drop(startCount).firstOrNull { it != null }
                if (first != null) return first
            }
            SystemClock.sleep(50)
        }
        synchronized(emissions) {
            return emissions.drop(startCount).firstOrNull { it != null }
        }
    }

    private fun emissionCount(emissions: MutableList<Bitmap?>): Int = synchronized(emissions) {
        emissions.size
    }

    private fun launchCompose(content: @Composable () -> Unit): RenderedCompose {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        scenario.onActivity { activity ->
            activity.setContent {
                BookclubTheme(content = content)
            }
        }
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
        return RenderedCompose(scenario)
    }

    private fun dominantChannel(bitmap: Bitmap): DominantChannel {
        var greenPixels = 0
        var bluePixels = 0
        for (y in 0 until bitmap.height step 4) {
            for (x in 0 until bitmap.width step 4) {
                val pixel = bitmap.getPixel(x, y)
                val red = Color.red(pixel)
                val green = Color.green(pixel)
                val blue = Color.blue(pixel)
                if (green > blue + 50 && green > red + 50) greenPixels++
                if (blue > green + 50 && blue > red + 50) bluePixels++
            }
        }
        return when {
            greenPixels > bluePixels + 100 -> DominantChannel.Green
            bluePixels > greenPixels + 100 -> DominantChannel.Blue
            else -> DominantChannel.Other
        }
    }

    private fun solidBitmap(color: Int): Bitmap = Bitmap.createBitmap(
        32,
        32,
        Bitmap.Config.ARGB_8888,
    ).apply { eraseColor(color) }

    private fun writeSolidImage(file: File, color: Int) {
        val bitmap = solidBitmap(color)
        try {
            file.outputStream().use { output ->
                assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output))
            }
        } finally {
            bitmap.recycle()
        }
    }

    private enum class DominantChannel { Green, Blue, Other }

    private class RenderedCompose(
        val scenario: ActivityScenario<MainActivity>,
    ) {
        fun snapshot(): Bitmap {
            lateinit var result: Bitmap
            scenario.onActivity { activity ->
                val contentView = activity.findViewById<android.view.View>(android.R.id.content)
                result = Bitmap.createBitmap(
                    contentView.width,
                    contentView.height,
                    Bitmap.Config.ARGB_8888,
                )
                contentView.draw(Canvas(result))
            }
            return result
        }
    }
}
