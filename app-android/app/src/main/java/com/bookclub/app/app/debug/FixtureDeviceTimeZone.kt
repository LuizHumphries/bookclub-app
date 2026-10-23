package com.bookclub.app.app.debug

import android.content.Intent
import com.bookclub.app.BuildConfig
import java.util.TimeZone

/**
 * Maestro launch hook: `launchApp.arguments.bookclubDeviceTimeZone` replaces the process
 * time zone so regression flows can reproduce device zones the emulator cannot select,
 * such as offset-only "GMT+05:30". Debug builds only; release builds never read it.
 */
object FixtureDeviceTimeZone {
    const val LaunchArgument = "bookclubDeviceTimeZone"

    fun applyLaunchOverride(intent: Intent?) {
        if (!BuildConfig.DEBUG) return
        val identifier = intent?.getStringExtra(LaunchArgument)?.takeIf { it.isNotEmpty() } ?: return
        TimeZone.setDefault(TimeZone.getTimeZone(identifier))
    }
}
