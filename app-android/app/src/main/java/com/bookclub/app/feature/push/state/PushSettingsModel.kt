package com.bookclub.app.feature.push.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.bookclub.app.core.auth.AuthService
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.changelog.ChangelogPresentation
import com.bookclub.app.core.product.changelog.ChangelogPresentationState
import com.bookclub.app.core.settings.EngagementSettings
import com.bookclub.app.core.settings.EngagementSettingsService
import com.bookclub.app.core.settings.ReadingTimeZoneSynchronizer
import com.bookclub.app.feature.push.models.PushSessionBinding
import com.bookclub.app.feature.push.models.PushSyncResult
import com.bookclub.app.feature.push.services.NotificationPermissionRuntime
import com.bookclub.app.feature.push.services.PushInstallationSynchronizer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Owns notification preferences, request lifetimes and the sign-out fence; registration stays in its synchronizer. */
internal class PushSettingsModel(
    val authService: AuthService,
    val pushSynchronizer: PushInstallationSynchronizer?,
    val engagementService: EngagementSettingsService,
    val readingTimeZoneSynchronizer: ReadingTimeZoneSynchronizer,
    val runtime: NotificationPermissionRuntime,
    private val copy: ProductCopy,
    private val scope: CoroutineScope,
) {
    var engagementSettings by mutableStateOf<EngagementSettings?>(null)
        private set
    var notificationsEnabled by mutableStateOf(false)
        private set
    var permissionGranted by mutableStateOf(false)
        private set
    var isConfigured by mutableStateOf(pushSynchronizer?.isConfigured == true)
        private set
    var isLoading by mutableStateOf(false)
        private set
    var isUpdating by mutableStateOf(false)
        private set
    var changelogPresentationPending by mutableStateOf(false)
        private set
    var changelogErrorMessage by mutableStateOf<String?>(null)
        private set
    var isChangelogAcknowledging by mutableStateOf(false)
        private set
    var isSignOutInProgress by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set
    private var changelogPresentationState = ChangelogPresentationState()
    private var epoch = 0L
    private val jobs = mutableSetOf<Job>()

    suspend fun load(language: ProductLanguage) {
        val accountID = authService.currentUser?.id ?: return
        val generation = authService.sessionGeneration ?: return
        val operation = epoch
        if (isSignOutInProgress) return
        isConfigured = pushSynchronizer?.isConfigured == true
        val granted = notificationPermissionGranted()
        if (!isCurrent(accountID, generation)) return
        permissionGranted = granted
        isLoading = true; errorMessage = null
        try {
            val settings = synchronizeTimeZone(accountID, generation, true)
            if (!isCurrent(accountID, generation)) return
            engagementSettings = settings
            changelogPresentationState = changelogPresentationState.observe(accountID, settings.lastPresentedChangelogSequence)
            changelogPresentationPending = changelogPresentationState.isPresented
            isLoading = false
            synchronizeIfPossible()
        } catch (error: CancellationException) { throw error
        } catch (_: Throwable) { if (isCurrent(accountID, generation)) errorMessage = text("notificationsLoadFailed", language)
        } finally { if (epoch == operation) isLoading = false }
    }

    fun setNotificationsEnabled(enabled: Boolean, language: ProductLanguage) {
        val accountID = authService.currentUser?.id ?: return
        val generation = authService.sessionGeneration ?: return
        if (isSignOutInProgress || isUpdating || engagementSettings == null) return
        if (!enabled) notificationsEnabled = false
        isUpdating = true
        launch { updateNotifications(enabled, accountID, generation, language) }
    }
    fun setStreakReminder(enabled: Boolean, language: ProductLanguage) = changePreferences(language) { it.copy(streakReminderEnabled = enabled) }
    fun setNewClubBookNotifications(enabled: Boolean, language: ProductLanguage) = changePreferences(language) { it.copy(newClubBookNotificationsEnabled = enabled) }
    fun setMilestoneNotifications(enabled: Boolean, language: ProductLanguage) = changePreferences(language) { it.copy(milestoneNotificationEnabled = enabled) }
    private fun changePreferences(language: ProductLanguage, update: (EngagementSettings) -> EngagementSettings) {
        val accountID = authService.currentUser?.id ?: return
        val generation = authService.sessionGeneration ?: return
        val settings = engagementSettings ?: return
        if (isSignOutInProgress || !notificationsEnabled || isUpdating) return
        isUpdating = true
        launch { updateEngagement(update(settings), accountID, generation, language) }
    }

    suspend fun updateNotifications(enabled: Boolean, accountID: String, expectedGeneration: Long, language: ProductLanguage) {
        val operation = epoch
        errorMessage = null
        try {
            if (!isCurrent(accountID, expectedGeneration)) return
            if (!enabled) {
                val result = pushSynchronizer?.disable(accountID, binding(accountID, expectedGeneration))
                if (!isCurrent(accountID, expectedGeneration)) return
                errorMessage = if (result == PushSyncResult.RetryableFailure) text("notificationsRetry", language) else null
                notificationsEnabled = false
                return
            }
            var granted = notificationPermissionGranted()
            if (!isCurrent(accountID, expectedGeneration)) return
            if (!granted) granted = runtime.requestAuthorization()
            if (!isCurrent(accountID, expectedGeneration)) return
            permissionGranted = granted
            if (!permissionGranted) { errorMessage = text("notificationsPermissionRequired", language); return }
            updateTimeZoneForOptIn(accountID, expectedGeneration)
            if (!isCurrent(accountID, expectedGeneration)) return
            val result = pushSynchronizer?.enable(accountID, true, binding(accountID, expectedGeneration)) ?: PushSyncResult.ConfigurationUnavailable
            if (!isCurrent(accountID, expectedGeneration)) return
            notificationsEnabled = result != PushSyncResult.PermissionRequired
            errorMessage = when (result) {
                PushSyncResult.PermissionRequired -> text("notificationsPermissionRequired", language)
                PushSyncResult.ConfigurationUnavailable -> text("notificationsUnavailable", language)
                PushSyncResult.RetryableFailure -> text("notificationsRetry", language)
                else -> null
            }
        } catch (error: CancellationException) { throw error
        } catch (_: Throwable) {
            if (isCurrent(accountID, expectedGeneration)) {
                errorMessage = text("notificationsRetry", language)
                if (enabled) notificationsEnabled = false
            }
        } finally { if (epoch == operation) isUpdating = false }
    }

    suspend fun updateEngagement(updated: EngagementSettings, accountID: String, expectedGeneration: Long, language: ProductLanguage) {
        val operation = epoch
        errorMessage = null
        try {
            if (!isCurrent(accountID, expectedGeneration)) return
            val saved = engagementService.updatePreferences(updated)
            if (isCurrent(accountID, expectedGeneration)) engagementSettings = saved
        } catch (error: CancellationException) { throw error
        } catch (_: Throwable) { if (isCurrent(accountID, expectedGeneration)) errorMessage = text("notificationsUpdateFailed", language)
        } finally { if (epoch == operation) isUpdating = false }
    }
    suspend fun updateTimeZoneForOptIn(accountID: String, expectedGeneration: Long) {
        val saved = synchronizeTimeZone(accountID, expectedGeneration, false)
        if (!isCurrent(accountID, expectedGeneration)) throw CancellationException("Push session changed")
        engagementSettings = saved
    }
    suspend fun synchronizeIfPossible() {
        val accountID = authService.currentUser?.id ?: return
        val generation = authService.sessionGeneration ?: return
        if (isSignOutInProgress) return
        val granted = notificationPermissionGranted()
        if (!isCurrent(accountID, generation)) return
        permissionGranted = granted
        try {
            val result = pushSynchronizer?.synchronize(accountID, permissionGranted, binding(accountID, generation))
            if (!isCurrent(accountID, generation)) return
            notificationsEnabled = if (result == PushSyncResult.PermissionRequired || result == PushSyncResult.Removed) false
                else pushSynchronizer?.hasConsent(accountID) == true
        } catch (error: CancellationException) { throw error
        } catch (_: Throwable) { /* Retained registration intent retries on the next foreground/mapping callback. */ }
    }
    suspend fun disableBeforeSignOut(accountID: String, expectedGeneration: Long): Boolean {
        if (isSignOutInProgress) return false
        isSignOutInProgress = true
        if (!sessionMatches(accountID, expectedGeneration)) { isSignOutInProgress = false; return false }
        return try {
            pushSynchronizer?.disable(accountID, binding(accountID, expectedGeneration, duringSignOut = true))
            sessionMatches(accountID, expectedGeneration).also { if (!it) isSignOutInProgress = false }
        } catch (_: CancellationException) { isSignOutInProgress = false; false
        } catch (_: Throwable) { sessionMatches(accountID, expectedGeneration).also { if (!it) isSignOutInProgress = false } }
    }
    fun finishSignOutAttempt() { isSignOutInProgress = false }
    fun acknowledgeChangelog(language: ProductLanguage) {
        val settings = engagementSettings ?: return
        val accountID = authService.currentUser?.id ?: return
        val generation = authService.sessionGeneration ?: return
        if (!changelogPresentationPending || isChangelogAcknowledging || settings.lastPresentedChangelogSequence >= ChangelogPresentation.CurrentSequence) return
        changelogErrorMessage = null; isChangelogAcknowledging = true
        launch {
            try {
                val saved = engagementService.updateChangelogSequence(ChangelogPresentation.CurrentSequence)
                if (!isCurrent(accountID, generation)) return@launch
                engagementSettings = saved
                changelogPresentationState = changelogPresentationState.acknowledged()
                changelogPresentationPending = false; isChangelogAcknowledging = false
            } catch (error: CancellationException) { throw error
            } catch (_: Throwable) {
                if (!isCurrent(accountID, generation)) return@launch
                isChangelogAcknowledging = false; changelogErrorMessage = text("changelogUpdateFailed", language)
                changelogPresentationState = changelogPresentationState.retry(); changelogPresentationPending = true
            }
        }
    }
    fun isCurrent(accountID: String, generation: Long) = !isSignOutInProgress && sessionMatches(accountID, generation)
    fun sessionMatches(accountID: String, generation: Long) = authService.currentUser?.id == accountID && authService.sessionGeneration == generation
    suspend fun notificationPermissionGranted() = runtime.refreshAuthorizationStatus()
    private suspend fun synchronizeTimeZone(accountID: String, generation: Long, force: Boolean) =
        readingTimeZoneSynchronizer.synchronize(accountID, generation, force) { isCurrent(accountID, generation) }
    private fun binding(accountID: String, generation: Long, duringSignOut: Boolean = false) = PushSessionBinding(accountID, generation) {
        sessionMatches(accountID, generation) && (duringSignOut || !isSignOutInProgress)
    }
    private fun text(key: String, language: ProductLanguage) = copy.text(key, language)
    private fun launch(work: suspend () -> Unit) {
        val job = scope.launch { work() }; jobs += job; job.invokeOnCompletion { jobs.remove(job) }
    }
    fun clearForSessionLoss() {
        epoch++; jobs.toList().forEach(Job::cancel); jobs.clear()
        engagementSettings = null; notificationsEnabled = false; permissionGranted = false; isLoading = false; isUpdating = false
        changelogPresentationPending = false; changelogErrorMessage = null; isChangelogAcknowledging = false
        isSignOutInProgress = false; errorMessage = null; changelogPresentationState = ChangelogPresentationState()
    }
}
