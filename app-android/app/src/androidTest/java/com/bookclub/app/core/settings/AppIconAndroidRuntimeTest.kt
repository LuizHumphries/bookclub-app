package com.bookclub.app.core.settings

import android.content.ComponentName
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppIconAndroidRuntimeTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val packageManager = context.packageManager

    @Test
    fun applicationAndAllLauncherAliasesResolveAdaptiveIcons() {
        val applicationInfo = packageManager.getApplicationInfo(
            context.packageName,
            android.content.pm.PackageManager.MATCH_DISABLED_COMPONENTS,
        )
        assertAdaptive(applicationInfo.loadIcon(packageManager), "application")

        BookclubAppIcon.entries.forEach { option ->
            val component = ComponentName(
                context.packageName,
                "${context.packageName}.${option.launcherAlias}",
            )
            val activityInfo = packageManager.getActivityInfo(
                component,
                android.content.pm.PackageManager.MATCH_DISABLED_COMPONENTS,
            )
            assertAdaptive(activityInfo.loadIcon(packageManager), option.launcherAlias)
        }
    }

    private fun assertAdaptive(drawable: Drawable, name: String) {
        assertTrue("$name should resolve an adaptive icon", drawable is AdaptiveIconDrawable)
    }
}
