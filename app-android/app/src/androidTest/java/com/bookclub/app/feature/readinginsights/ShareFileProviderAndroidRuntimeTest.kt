package com.bookclub.app.feature.readinginsights

import android.graphics.Bitmap
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bookclub.app.feature.readinginsights.views.RetrospectivaShareRenderer
import com.bookclub.app.testing.ShareUriRecipientTestActivity
import java.io.File
import java.io.ByteArrayOutputStream
import java.io.FileInputStream
import java.security.MessageDigest
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ShareFileProviderAndroidRuntimeTest {
    @Test
    fun productionSendIntentGrantsSeparateLocalRecipientReadAccess() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val targetContext = instrumentation.targetContext
        val recipientContext = instrumentation.context
        val png = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        val bytes = ByteArrayOutputStream().use { output ->
            png.compress(Bitmap.CompressFormat.PNG, 100, output)
            png.recycle()
            output.toByteArray()
        }
        val shareDirectory = File(targetContext.cacheDir, "retrospectiva").apply { mkdirs() }
        val file = File(shareDirectory, "retrospectiva-share-proof-${UUID.randomUUID()}.png")
        file.writeBytes(bytes)
        var grantedUri: Uri? = null
        val proofPreferencesName = "share-recipient-${UUID.randomUUID()}"

        try {
            val chooser = RetrospectivaShareRenderer.chooserIntent(targetContext, file)
            val send = requireNotNull(chooser.getParcelableExtra(Intent.EXTRA_INTENT) as? Intent)
            val uri = requireNotNull(send.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri)
            grantedUri = uri
            assertEquals("image/png", send.type)
            assertNotNull(send.clipData)
            assertTrue(send.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)

            val recipient = ComponentName(recipientContext.packageName, ShareUriRecipientTestActivity::class.java.name)
            send.putExtra("proofPreferences", proofPreferencesName)
            send.component = recipient
            send.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            targetContext.startActivity(send)
            val deadline = System.currentTimeMillis() + 5_000
            var proofXml = ""
            while (System.currentTimeMillis() < deadline) {
                proofXml = readRecipientPreferences(instrumentation, recipientContext.packageName, proofPreferencesName)
                if (proofXml.contains("name=\"sha256\"") || proofXml.contains("name=\"error\"")) break
                Thread.sleep(50)
            }
            assertTrue("Separate-UID recipient failed to read the content URI: $proofXml", proofXml.contains(sha256(bytes)))
            assertFalse("Recipient reported a URI read error: $proofXml", proofXml.contains("name=\"error\">"))
            assertTrue("The shared content URI must remain backed by the PNG", file.exists())
            assertTrue("The URI must use FileProvider", uri.scheme == "content")
        } finally {
            grantedUri?.let { targetContext.revokeUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            file.delete()
        }
    }

    private fun readRecipientPreferences(
        instrumentation: android.app.Instrumentation,
        packageName: String,
        name: String,
    ): String {
        val path = "/data/data/$packageName/shared_prefs/$name.xml"
        val descriptor = instrumentation.uiAutomation.executeShellCommand("run-as $packageName cat $path")
        return FileInputStream(descriptor.fileDescriptor).bufferedReader().use { it.readText() }
            .also { descriptor.close() }
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

}
