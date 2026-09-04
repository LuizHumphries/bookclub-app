package com.bookclub.app.core.settings

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.RequiresApi

enum class BookclubAppIcon(
    val id: String,
    val launcherAlias: String,
    val enabledByDefault: Boolean = false,
) {
    NooklingA1("nookling-a1", "IconA1", enabledByDefault = true),
    NooklingA2("nookling-a2", "IconA2"),
    NooklingA3("nookling-a3", "IconA3"),
    NooklingA4("nookling-a4", "IconA4"),
    NooklingA5("nookling-a5", "IconA5"),
    NooklingA6("nookling-a6", "IconA6");

    companion object {
        fun forAlias(alias: String?): BookclubAppIcon =
            entries.firstOrNull { it.launcherAlias == alias } ?: NooklingA1
    }
}

/** Owns Android's native launcher-alias state; UI and preferences never infer it. */
class AppIconManager(context: Context) {
    private val appContext = context.applicationContext
    private val packageManager = appContext.packageManager

    fun current(): BookclubAppIcon {
        return BookclubAppIcon.entries.firstOrNull { icon ->
            packageManager.getComponentEnabledSetting(component(icon)) ==
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } ?: BookclubAppIcon.entries.firstOrNull { icon ->
            icon.enabledByDefault &&
                packageManager.getComponentEnabledSetting(component(icon)) ==
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
        } ?: BookclubAppIcon.NooklingA1
    }

    fun set(icon: BookclubAppIcon) {
        if (current() == icon) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            setAtomically(icon)
        } else {
            // Enable first so older launchers never observe a moment with no entry point.
            setState(icon, PackageManager.COMPONENT_ENABLED_STATE_ENABLED)
            BookclubAppIcon.entries
                .filterNot { it == icon }
                .forEach { setState(it, PackageManager.COMPONENT_ENABLED_STATE_DISABLED) }
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun setAtomically(icon: BookclubAppIcon) {
        packageManager.setComponentEnabledSettings(
            BookclubAppIcon.entries.map { option ->
                PackageManager.ComponentEnabledSetting(
                    component(option),
                    if (option == icon) {
                        PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                    } else {
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                    },
                    PackageManager.DONT_KILL_APP,
                )
            }
        )
    }

    private fun setState(icon: BookclubAppIcon, state: Int) {
        packageManager.setComponentEnabledSetting(
            component(icon),
            state,
            PackageManager.DONT_KILL_APP,
        )
    }

    private fun component(icon: BookclubAppIcon): ComponentName = ComponentName(
        appContext.packageName,
        "${appContext.packageName}.${icon.launcherAlias}",
    )
}
