package com.bookclub.app.feature.push

import com.bookclub.app.app.SessionState
import com.bookclub.app.app.SessionStore
import com.bookclub.app.app.sessionRunCatching
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.core.product.changelog.ChangelogPresentation
import com.bookclub.app.core.product.changelog.ChangelogPresentationState
import com.bookclub.app.core.product.changelog.EngagementSettings
import com.bookclub.app.core.push.PushSessionBinding
import com.bookclub.app.core.push.PushTokenSyncResult
import com.bookclub.app.core.push.PushTokenSynchronizer
import java.util.TimeZone
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

internal class PushController(
    private val store: SessionStore,
    private val productRepository: ProductRepository,
    private val copy: ProductCopy,
    private val pushTokenSynchronizer: PushTokenSynchronizer?,
) {
    private val mutableState = store.mutableState
    private val viewModelScope = store.scope
    private var sessionGeneration: Long by store::sessionGeneration
    private var changelogPresentationState: ChangelogPresentationState by store::changelogPresentationState
    private val itLanguage = store::itLanguage
    private val updateAccountState = store::updateAccountState

    fun enableNotifications(notificationPermissionGranted: Boolean) {
        val accountID = (mutableState.value.session as? SessionState.Authenticated)?.user?.id ?: return
        if (mutableState.value.form.isSubmitting ||
            mutableState.value.product.account.isUpdatingEngagementSettings
        ) return
        val capturedSessionGeneration = sessionGeneration
        updateAccountState {
            it.copy(
                notificationError = null,
                notificationsPermissionGranted = notificationPermissionGranted,
                isUpdatingEngagementSettings = true,
            )
        }
        viewModelScope.launch {
            val sessionBinding = pushSessionBinding(accountID, capturedSessionGeneration)
            val synchronizer = pushTokenSynchronizer
            if (!isCurrentPushSession(accountID, capturedSessionGeneration)) return@launch
            if (notificationPermissionGranted && synchronizer != null) {
                val initialized = try {
                    productRepository.updateEngagementSettings(
                        timeZone = TimeZone.getDefault().id,
                    )
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Throwable) {
                    if (isCurrentPushSession(accountID, capturedSessionGeneration)) {
                        updateAccountState {
                            it.copy(
                                isUpdatingEngagementSettings = false,
                                notificationError = copy.text("notificationsUpdateFailed", itLanguage()),
                            )
                        }
                    }
                    return@launch
                }
                if (!isCurrentPushSession(accountID, capturedSessionGeneration)) return@launch
                updateAccountState { it.copy(engagementSettings = initialized) }
            }
            val result = synchronizer?.enable(
                accountID,
                notificationPermissionGranted,
                sessionBinding,
            )
                ?: PushTokenSyncResult.ConfigurationUnavailable
            if (!isCurrentPushSession(accountID, capturedSessionGeneration)) return@launch
            when (result) {
                PushTokenSyncResult.Registered -> updateAccountState {
                    it.copy(
                        isUpdatingEngagementSettings = false,
                        notificationsEnabled = true,
                        notificationError = null,
                    )
                }
                PushTokenSyncResult.PermissionRequired -> updateAccountState {
                    it.copy(
                        isUpdatingEngagementSettings = false,
                        notificationsEnabled = false,
                        notificationError = copy.text("notificationsPermissionRequired", itLanguage()),
                    )
                }
                PushTokenSyncResult.ConfigurationUnavailable -> updateAccountState {
                    it.copy(
                        isUpdatingEngagementSettings = false,
                        notificationsEnabled = true,
                        notificationError = copy.text("notificationsUnavailable", itLanguage()),
                    )
                }
                PushTokenSyncResult.RetryableFailure -> updateAccountState {
                    it.copy(
                        isUpdatingEngagementSettings = false,
                        notificationsEnabled = true,
                        notificationError = copy.text("notificationsRetry", itLanguage()),
                    )
                }
                PushTokenSyncResult.NothingToDo, PushTokenSyncResult.Removed -> updateAccountState {
                    it.copy(
                        isUpdatingEngagementSettings = false,
                        notificationsEnabled = true,
                        notificationError = null,
                    )
                }
            }
            loadEngagementSettings(force = true)
        }
    }

    fun disableNotifications() {
        val accountID = (mutableState.value.session as? SessionState.Authenticated)?.user?.id ?: return
        if (mutableState.value.form.isSubmitting ||
            mutableState.value.product.account.isUpdatingEngagementSettings
        ) return
        val capturedSessionGeneration = sessionGeneration
        updateAccountState {
            it.copy(
                isUpdatingEngagementSettings = true,
                notificationsEnabled = false,
                notificationError = null,
            )
        }
        viewModelScope.launch {
            val result = pushTokenSynchronizer?.disable(
                accountID,
                pushSessionBinding(accountID, capturedSessionGeneration),
            )
            if (!isCurrentPushSession(accountID, capturedSessionGeneration)) return@launch
            val failureCopyKey: String? = when (result) {
                PushTokenSyncResult.RetryableFailure -> "notificationsRetry"
                PushTokenSyncResult.ConfigurationUnavailable,
                PushTokenSyncResult.NothingToDo,
                PushTokenSyncResult.Registered,
                PushTokenSyncResult.Removed,
                PushTokenSyncResult.PermissionRequired,
                null -> null
            }
            updateAccountState {
                it.copy(
                    isUpdatingEngagementSettings = false,
                    notificationError = failureCopyKey?.let { key -> copy.text(key, itLanguage()) },
                )
            }
        }
    }

    fun setStreakReminder(enabled: Boolean) {
        if (!mutableState.value.product.account.notificationsEnabled) return
        val settings = mutableState.value.product.account.engagementSettings ?: return
        updateEngagementSettings(
            settings.copy(streakReminderEnabled = enabled),
        )
    }

    fun setNewClubBookNotifications(enabled: Boolean) {
        if (!mutableState.value.product.account.notificationsEnabled) return
        val settings = mutableState.value.product.account.engagementSettings ?: return
        updateEngagementSettings(
            settings.copy(newClubBookNotificationsEnabled = enabled),
        )
    }

    fun setMilestoneNotifications(enabled: Boolean) {
        if (!mutableState.value.product.account.notificationsEnabled) return
        val settings = mutableState.value.product.account.engagementSettings ?: return
        updateEngagementSettings(
            settings.copy(milestoneNotificationEnabled = enabled),
        )
    }

    fun setStreakReminderHour(hour: Int) {
        val settings = mutableState.value.product.account.engagementSettings ?: return
        updateEngagementSettings(settings.copy(streakReminderLocalHour = hour.coerceIn(0, 23)))
    }

    internal fun synchronizePush(permissionGranted: Boolean) {
        val accountID = (mutableState.value.session as? SessionState.Authenticated)?.user?.id ?: return
        val capturedSessionGeneration = sessionGeneration
        val sessionBinding = pushSessionBinding(accountID, capturedSessionGeneration)
        updateAccountState { current ->
            current.copy(
                notificationsEnabled = pushTokenSynchronizer?.hasConsent(accountID) == true,
                notificationsPermissionGranted = permissionGranted,
                notificationsAvailable = pushTokenSynchronizer?.isConfigured == true,
            )
        }
        viewModelScope.launch {
            val result = pushTokenSynchronizer?.synchronize(
                accountID,
                permissionGranted,
                sessionBinding,
            )
                ?: PushTokenSyncResult.ConfigurationUnavailable
            if (!isCurrentPushSession(accountID, capturedSessionGeneration)) return@launch
            if (result == PushTokenSyncResult.PermissionRequired) {
                updateAccountState { it.copy(notificationsEnabled = false) }
            } else if (result == PushTokenSyncResult.RetryableFailure) {
                updateAccountState { it.copy(notificationError = copy.text("notificationsRetry", itLanguage())) }
            }
        }
    }

    internal fun pushSessionBinding(accountID: String, generation: Long): PushSessionBinding =
        PushSessionBinding(accountId = accountID, generation = generation) {
            isCurrentPushSession(accountID, generation)
        }

    internal fun isCurrentPushSession(accountID: String, generation: Long): Boolean {
        val authenticated = mutableState.value.session as? SessionState.Authenticated
        return authenticated?.user?.id == accountID && sessionGeneration == generation
    }

    internal fun loadEngagementSettings(force: Boolean = false) {
        if (!force && mutableState.value.product.account.engagementSettings != null) return
        val accountID = (mutableState.value.session as? SessionState.Authenticated)?.user?.id ?: return
        val capturedSessionGeneration = sessionGeneration
        updateAccountState { it.copy(isLoadingEngagementSettings = true, notificationError = null) }
        viewModelScope.launch {
            if (!isCurrentPushSession(accountID, capturedSessionGeneration)) return@launch
            val result = sessionRunCatching { productRepository.getEngagementSettings() }
            if (!isCurrentPushSession(accountID, capturedSessionGeneration)) return@launch
            result
                .onSuccess { settings ->
                    changelogPresentationState = changelogPresentationState.observe(
                        accountId = accountID,
                        lastPresentedSequence = settings.lastPresentedChangelogSequence,
                    )
                    updateAccountState {
                        it.copy(
                            engagementSettings = settings,
                            isLoadingEngagementSettings = false,
                            isChangelogDialogPresented =
                                changelogPresentationState.isPresented,
                            changelogAcknowledgementError = null,
                        )
                    }
                }
                .onFailure {
                    updateAccountState {
                        it.copy(
                            isLoadingEngagementSettings = false,
                            notificationError = copy.text("notificationsLoadFailed", itLanguage()),
                        )
                    }
                }
        }
    }

    internal fun updateEngagementSettings(settings: com.bookclub.app.core.product.changelog.EngagementSettings) {
        val accountID = (mutableState.value.session as? SessionState.Authenticated)?.user?.id ?: return
        val capturedSessionGeneration = sessionGeneration
        updateAccountState { it.copy(isUpdatingEngagementSettings = true, notificationError = null) }
        val timezone = TimeZone.getDefault().id
        viewModelScope.launch {
            if (!isCurrentPushSession(accountID, capturedSessionGeneration)) return@launch
            val result = sessionRunCatching {
                productRepository.updateEngagementSettings(
                    timeZone = timezone,
                    streakReminderEnabled = settings.streakReminderEnabled,
                    streakReminderLocalHour = settings.streakReminderLocalHour,
                    newClubBookNotificationsEnabled = settings.newClubBookNotificationsEnabled,
                    milestoneNotificationEnabled = settings.milestoneNotificationEnabled,
                )
            }
            if (!isCurrentPushSession(accountID, capturedSessionGeneration)) return@launch
            result
                .onSuccess { updated ->
                    updateAccountState { it.copy(engagementSettings = updated, isUpdatingEngagementSettings = false) }
                }
                .onFailure {
                    updateAccountState {
                        it.copy(
                            isUpdatingEngagementSettings = false,
                            notificationError = copy.text("notificationsUpdateFailed", itLanguage()),
                        )
                    }
                }
        }
    }

    /** Acknowledges the release only after the final modal action is tapped. */
    fun acknowledgeChangelog() {
        val accountID = (mutableState.value.session as? SessionState.Authenticated)?.user?.id ?: return
        val current = mutableState.value.product.account.engagementSettings
        if (current == null) return
        if (current.lastPresentedChangelogSequence >= ChangelogPresentation.CurrentSequence) {
            changelogPresentationState = changelogPresentationState.acknowledged()
            updateAccountState { it.copy(isChangelogDialogPresented = false) }
            return
        }
        if (mutableState.value.product.account.isChangelogAcknowledging) return
        val capturedSessionGeneration = sessionGeneration
        updateAccountState {
            it.copy(
                changelogAcknowledgementError = null,
                isChangelogAcknowledging = true,
            )
        }
        viewModelScope.launch {
            val result = sessionRunCatching {
                productRepository.updateEngagementSettings(
                    lastPresentedChangelogSequence = ChangelogPresentation.CurrentSequence,
                )
            }
            if (!isCurrentPushSession(accountID, capturedSessionGeneration)) return@launch
            result.onSuccess { saved ->
                changelogPresentationState = changelogPresentationState.acknowledged()
                updateAccountState {
                    it.copy(
                        engagementSettings = saved,
                        isChangelogDialogPresented = false,
                        isChangelogAcknowledging = false,
                    )
                }
            }.onFailure {
                changelogPresentationState = changelogPresentationState.retry()
                updateAccountState {
                    it.copy(
                        isChangelogDialogPresented = true,
                        changelogAcknowledgementError = copy.text("changelogUpdateFailed", itLanguage()),
                        isChangelogAcknowledging = false,
                    )
                }
            }
        }
    }
}
