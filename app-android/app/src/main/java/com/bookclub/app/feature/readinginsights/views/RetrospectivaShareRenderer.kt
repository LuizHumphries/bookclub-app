package com.bookclub.app.feature.readinginsights.views

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.core.content.FileProvider
import com.bookclub.app.BuildConfig
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.readinginsights.components.RetrospectivaShareCard
import com.bookclub.app.feature.readinginsights.models.RetrospectivaSnapshot
import com.bookclub.app.ui.theme.BookclubTheme
import com.bookclub.app.ui.theme.BookclubPerksMetric
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Android rendering and sharing adapter for the same preview card used by the SwiftUI feature. */
internal object RetrospectivaShareRenderer {
    val PixelWidth = (BookclubPerksMetric.shareWidth.value * BookclubPerksMetric.shareScale).toInt()
    val PixelHeight = (BookclubPerksMetric.shareHeight.value * BookclubPerksMetric.shareScale).toInt()

    suspend fun render(
        context: Context,
        snapshot: RetrospectivaSnapshot,
        identity: String?,
        copy: BookclubCopy,
        darkTheme: Boolean,
    ): Bitmap = withContext(Dispatchers.Main.immediate) {
        val activity = context.activity() ?: error("An activity is required to render the share card")
        val parent = activity.findViewById<ViewGroup>(android.R.id.content) ?: error("The activity content view is unavailable")
        val composeView = ComposeView(activity)
        parent.addView(composeView, FrameLayout.LayoutParams(PixelWidth, PixelHeight))
        try {
            composeView.setContent {
                androidx.compose.runtime.CompositionLocalProvider(
                    LocalDensity provides Density(BookclubPerksMetric.shareScale.toFloat(), 1f),
                ) {
                    BookclubTheme(darkTheme = darkTheme) {
                        RetrospectivaShareCard(snapshot, identity, copy)
                    }
                }
            }
            composeView.measure(
                View.MeasureSpec.makeMeasureSpec(PixelWidth, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(PixelHeight, View.MeasureSpec.EXACTLY),
            )
            composeView.layout(0, 0, PixelWidth, PixelHeight)
            Bitmap.createBitmap(PixelWidth, PixelHeight, Bitmap.Config.ARGB_8888).also { bitmap ->
                composeView.draw(Canvas(bitmap))
            }
        } finally {
            composeView.disposeComposition()
            parent.removeView(composeView)
        }
    }

    fun writeTemporaryPNG(context: Context, bitmap: Bitmap): File {
        val directory = File(context.cacheDir, "retrospectiva").apply { mkdirs() }
        val staleBefore = System.currentTimeMillis() - 24 * 60 * 60 * 1000L
        directory.listFiles()?.filter { it.lastModified() < staleBefore }?.forEach(File::delete)
        val file = File(directory, "retrospectiva-${java.util.UUID.randomUUID()}.png")
        file.outputStream().use { output ->
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) { "PNG encoding failed" }
        }
        return file
    }

    fun scheduleCleanup(file: File) {
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ file.delete() }, 10 * 60 * 1000L)
    }

    fun chooserIntent(context: Context, file: File): Intent {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${BuildConfig.APPLICATION_ID}.fileprovider",
            file,
        )
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = android.content.ClipData.newUri(context.contentResolver, "Retrospectiva", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(send, null)
    }

    private fun Context.activity(): Activity? {
        var current: Context = this
        while (current is android.content.ContextWrapper) {
            if (current is Activity) return current
            current = current.baseContext
        }
        return null
    }
}
