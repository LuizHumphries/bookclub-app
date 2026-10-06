package com.bookclub.app.core.settings

import android.content.Context
import com.bookclub.app.core.copy.ProductLanguage
import java.util.Locale

enum class BookclubAppearance {
    Light,
    Dark,
}

/** The wire value is the API `order` query parameter. */
enum class ProgressHistorySort(val wireValue: String) {
    Recorded("recorded"),
    Read("read"),
}

data class PreferenceSnapshot(
    val language: ProductLanguage,
    val appearance: BookclubAppearance,
    val progressHistorySort: ProgressHistorySort = ProgressHistorySort.Recorded,
)

/** Non-secret reader choices. Authentication and FCM tokens never enter this store. */
class AppPreferences(context: Context) {
    private val preferences = context.getSharedPreferences(Name, Context.MODE_PRIVATE)

    fun load(): PreferenceSnapshot {
        val defaultLanguage = ProductLanguage.fromLocale(Locale.getDefault())
        val language = preferences.getString(LanguageKey, null)
            ?.let { raw -> ProductLanguage.entries.firstOrNull { it.tag == raw } }
            ?: defaultLanguage
        val appearance = preferences.getString(AppearanceKey, null)
            ?.let { raw -> BookclubAppearance.entries.firstOrNull { it.name == raw } }
            ?: BookclubAppearance.Light
        val progressHistorySort = preferences.getString(ProgressHistorySortKey, null)
            ?.let { raw -> ProgressHistorySort.entries.firstOrNull { it.wireValue == raw } }
            ?: ProgressHistorySort.Recorded
        return PreferenceSnapshot(language, appearance, progressHistorySort)
    }

    fun setLanguage(language: ProductLanguage) {
        preferences.edit().putString(LanguageKey, language.tag).apply()
    }

    fun setAppearance(appearance: BookclubAppearance) {
        preferences.edit().putString(AppearanceKey, appearance.name).apply()
    }

    fun setProgressHistorySort(sort: ProgressHistorySort) {
        preferences.edit().putString(ProgressHistorySortKey, sort.wireValue).apply()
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
        const val ProgressHistorySortKey = "progress_history_sort"
        const val NotificationPermissionPromptV1AttemptedKey =
            "notification_permission_prompt_v1_attempted"
    }
}
