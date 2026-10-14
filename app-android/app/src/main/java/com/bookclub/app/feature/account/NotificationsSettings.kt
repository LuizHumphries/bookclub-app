package com.bookclub.app.feature.account

import androidx.compose.foundation.background
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.components.BookclubSettingsGroup
import com.bookclub.app.ui.components.BookclubSettingsRow
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun NotificationsSettings(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
    requestPermission: () -> Unit,
) {
    val language = state.language
    val account = state.product.account
    val masterControlEnabled = account.engagementSettings != null &&
        !account.isLoadingEngagementSettings &&
        !account.isUpdatingEngagementSettings &&
        !state.form.isSubmitting
    val categoryInteractionReady = account.engagementSettings != null &&
        !account.isLoadingEngagementSettings &&
        !account.isUpdatingEngagementSettings &&
        !state.form.isSubmitting
    BookclubSettingsGroup(copy.text("accountSectionNotifications", language)) {
        BookclubSettingsRow(
            title = copy.text("notificationsRow", language),
            modifier = Modifier.background(BookclubThemeValues.colors.primaryTint08),
            actionTone = masterControlEnabled,
            enabled = masterControlEnabled,
            onClick = {
                if (account.notificationsEnabled) actions.disableNotifications() else requestPermission()
            },
            trailing = {
                Switch(
                    checked = account.notificationsEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled) requestPermission() else actions.disableNotifications()
                    },
                    enabled = masterControlEnabled,
                )
            },
        )

        val engagementSettings = account.engagementSettings
        val streakReminderEnabled = engagementSettings?.streakReminderEnabled == true
        val newClubBookNotificationsEnabled = engagementSettings?.newClubBookNotificationsEnabled == true
        val milestoneNotificationsEnabled = engagementSettings?.milestoneNotificationEnabled == true

        BookclubDivider()
        BookclubSettingsRow(
            title = copy.text("streakReminderRow", language),
            modifier = Modifier.alpha(
                if (account.notificationsEnabled) BookclubLayout.fullAlpha
                else BookclubLayout.notificationCategoriesDisabledAlpha,
            ),
            enabled = categoryInteractionReady,
            onClick = if (account.notificationsEnabled && engagementSettings != null) {
                { actions.setStreakReminder(!streakReminderEnabled) }
            } else null,
            trailing = {
                NotificationSettingSwitch(
                    title = copy.text("streakReminderRow", language),
                    checked = streakReminderEnabled,
                    enabled = categoryInteractionReady,
                    semanticallyEnabled = account.notificationsEnabled,
                    checkedStateLabel = copy.text(
                        if (streakReminderEnabled) "notificationsOnValue" else "notificationsOffValue",
                        language,
                    ),
                    onCheckedChange = if (account.notificationsEnabled) {
                        { enabled ->
                            if (engagementSettings != null) actions.setStreakReminder(enabled)
                        }
                    } else null,
                )
            },
        )
        BookclubDivider()
        BookclubSettingsRow(
            title = copy.text("newClubBookNotificationsRow", language),
            modifier = Modifier.alpha(
                if (account.notificationsEnabled) BookclubLayout.fullAlpha
                else BookclubLayout.notificationCategoriesDisabledAlpha,
            ),
            enabled = categoryInteractionReady,
            onClick = if (account.notificationsEnabled && engagementSettings != null) {
                { actions.setNewClubBookNotifications(!newClubBookNotificationsEnabled) }
            } else null,
            trailing = {
                NotificationSettingSwitch(
                    title = copy.text("newClubBookNotificationsRow", language),
                    checked = newClubBookNotificationsEnabled,
                    enabled = categoryInteractionReady,
                    semanticallyEnabled = account.notificationsEnabled,
                    checkedStateLabel = copy.text(
                        if (newClubBookNotificationsEnabled) "notificationsOnValue" else "notificationsOffValue",
                        language,
                    ),
                    onCheckedChange = if (account.notificationsEnabled) {
                        { enabled ->
                            if (engagementSettings != null) actions.setNewClubBookNotifications(enabled)
                        }
                    } else null,
                )
            },
        )
        BookclubDivider()
        BookclubSettingsRow(
            title = copy.text("milestoneNotificationsRow", language),
            modifier = Modifier.alpha(
                if (account.notificationsEnabled) BookclubLayout.fullAlpha
                else BookclubLayout.notificationCategoriesDisabledAlpha,
            ),
            enabled = categoryInteractionReady,
            onClick = if (account.notificationsEnabled && engagementSettings != null) {
                { actions.setMilestoneNotifications(!milestoneNotificationsEnabled) }
            } else null,
            trailing = {
                NotificationSettingSwitch(
                    title = copy.text("milestoneNotificationsRow", language),
                    checked = milestoneNotificationsEnabled,
                    enabled = categoryInteractionReady,
                    semanticallyEnabled = account.notificationsEnabled,
                    checkedStateLabel = copy.text(
                        if (milestoneNotificationsEnabled) "notificationsOnValue" else "notificationsOffValue",
                        language,
                    ),
                    onCheckedChange = if (account.notificationsEnabled) {
                        { enabled ->
                            if (engagementSettings != null) actions.setMilestoneNotifications(enabled)
                        }
                    } else null,
                )
            },
        )
    }
}
