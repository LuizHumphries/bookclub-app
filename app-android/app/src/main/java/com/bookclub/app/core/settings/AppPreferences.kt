package com.bookclub.app.core.settings

import android.content.Context
import com.bookclub.app.core.copy.ProductLanguage
import java.util.Locale

enum class BookclubAppearance {
    Light,
    Dark,
}

/** The wire value is the API `order` query parameter. The app only asks for `Recorded` (insertion order). */
enum class ProgressHistorySort(val wireValue: String) {
    Recorded("recorded"),
    Read("read"),
}

data class PreferenceSnapshot(
    val language: ProductLanguage,
    val appearance: BookclubAppearance,
)

/** Non-secret reader choices. Authentication and FCM tokens never enter this store. */
class AppPreferences(context: Context) {
    private val preferences = context.getSharedPreferences(Name, Context.MODE_PRIVATE)

    fun chosenLanguage(): ProductLanguage? = preferences.getString(LanguageKey, null)
        ?.let { raw -> ProductLanguage.entries.firstOrNull { it.tag == raw } }

    fun load(): PreferenceSnapshot {
        val defaultLanguage = ProductLanguage.fromLocale(Locale.getDefault())
        val language = preferences.getString(LanguageKey, null)
            ?.let { raw -> ProductLanguage.entries.firstOrNull { it.tag == raw } }
            ?: defaultLanguage
        val appearance = preferences.getString(AppearanceKey, null)
            ?.let { raw -> BookclubAppearance.entries.firstOrNull { it.name == raw } }
            ?: BookclubAppearance.Light
        return PreferenceSnapshot(language, appearance)
    }

    fun setLanguage(language: ProductLanguage) {
        preferences.edit().putString(LanguageKey, language.tag).apply()
    }

    fun setAppearance(appearance: BookclubAppearance) {
        preferences.edit().putString(AppearanceKey, appearance.name).apply()
    }

    fun lastReportedReadingTimeZone(accountID: String): String? =
        preferences.getString(ReadingTimeZoneKeyPrefix + accountID, null)

    fun setLastReportedReadingTimeZone(accountID: String, timeZone: String) {
        preferences.edit().putString(ReadingTimeZoneKeyPrefix + accountID, timeZone).apply()
    }

    fun lastLibraryImportID(accountID: String): String? =
        preferences.getString(LibraryImportKeyPrefix + accountID, null)

    fun setLibraryImportID(accountID: String, importID: String) {
        preferences.edit().putString(LibraryImportKeyPrefix + accountID, importID).apply()
    }

    fun removeLibraryImportID(accountID: String) {
        preferences.edit().remove(LibraryImportKeyPrefix + accountID).apply()
    }

    /**
     * Claims the device-level v1 first-launch notification prompt. The synchronous
     * commit is intentional: callers invoke this immediately before launching the
     * native permission request, so an interruption or relaunch cannot create a
     * second attempt.
     */
    fun claimNotificationPermissionPromptV1(): Boolean {
        if (preferences.getBoolean(NotificationPermissionPromptV1AttemptedKey, false)) {
            return false
        }
        return preferences.edit()
            .putBoolean(NotificationPermissionPromptV1AttemptedKey, true)
            .commit()
    }

    fun notificationPermissionPromptV1Attempted(): Boolean =
        preferences.getBoolean(NotificationPermissionPromptV1AttemptedKey, false)

    private companion object {
        const val Name = "bookclub.preferences"
        const val LanguageKey = "language"
        const val AppearanceKey = "appearance"
        const val ReadingTimeZoneKeyPrefix = "reading_timezone.last_reported."
        const val LibraryImportKeyPrefix = "bookclub.library-import.last-id."
        const val NotificationPermissionPromptV1AttemptedKey =
            "notification_permission_prompt_v1_attempted"
    }
}
