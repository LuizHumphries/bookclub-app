package com.bookclub.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.settings.AppIconManager
import com.bookclub.app.core.settings.AppPreferences
import com.bookclub.app.core.settings.BookclubAppIcon
import com.bookclub.app.core.settings.BookclubAppearance
import java.util.Locale
import kotlinx.coroutines.CancellationException

fun interface RegionProviding {
    suspend fun currentRegionCode(): String?
}

class DeviceRegionProvider : RegionProviding {
    override suspend fun currentRegionCode(): String? = Locale.getDefault().country
}

/** Device preferences shared through the Compose environment, like SwiftUI AppSettings. */
class AppSettings(
    private val preferences: AppPreferences,
    private val iconManager: AppIconManager,
    private val regionProvider: RegionProviding = DeviceRegionProvider(),
) {
    private var hasChosenLanguage = preferences.chosenLanguage() != null

    private var selectedLanguage by mutableStateOf(preferences.chosenLanguage() ?: languageForRegion(Locale.getDefault().country))
    val language: ProductLanguage get() = selectedLanguage

    private var selectedTheme by mutableStateOf(preferences.load().appearance)
    var theme: BookclubAppearance
        get() = selectedTheme
        set(value) {
            if (value == selectedTheme) return
            preferences.setAppearance(value)
            selectedTheme = value
        }

    var icon by mutableStateOf(iconManager.current())
        private set

    var notificationPermissionPromptV1Attempted by mutableStateOf(preferences.notificationPermissionPromptV1Attempted())
        private set

    fun claimNotificationPermissionPromptV1(): Boolean {
        if (notificationPermissionPromptV1Attempted) return false
        val claimed = preferences.claimNotificationPermissionPromptV1()
        notificationPermissionPromptV1Attempted = preferences.notificationPermissionPromptV1Attempted()
        return claimed
    }

    fun setLanguage(language: ProductLanguage) {
        hasChosenLanguage = true
        preferences.setLanguage(language)
        selectedLanguage = language
    }

    suspend fun refreshLanguage() {
        if (hasChosenLanguage) return
        selectedLanguage = languageForRegion(regionProvider.currentRegionCode())
    }

    suspend fun setIcon(icon: BookclubAppIcon) {
        if (icon == this.icon) return
        try {
            iconManager.set(icon)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            // As on iOS, retain the native launcher's authoritative value on failure.
        }
        this.icon = iconManager.current()
    }

    private fun languageForRegion(region: String?): ProductLanguage =
        if (region.equals("BR", ignoreCase = true)) ProductLanguage.PortugueseBR else ProductLanguage.EnglishUS
}
