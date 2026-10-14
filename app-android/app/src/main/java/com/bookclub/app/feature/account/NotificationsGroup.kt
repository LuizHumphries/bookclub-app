package com.bookclub.app.feature.account

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.components.BookclubSettingsGroup
import com.bookclub.app.ui.components.BookclubSettingsRow
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun NotificationsGroup(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val context = LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        actions.enableNotifications(granted && NotificationManagerCompat.from(context).areNotificationsEnabled())
    }
    val requestPermission = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            actions.enableNotifications(NotificationManagerCompat.from(context).areNotificationsEnabled())
        }
    }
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
    val categoryOpacity = if (account.notificationsEnabled) {
        BookclubLayout.fullAlpha
    } else {
        BookclubLayout.notificationCategoriesDisabledAlpha
    }
    val engagementSettings = account.engagementSettings
    val acceptsChange = account.notificationsEnabled && engagementSettings != null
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

        BookclubDivider()
        NotificationCategoryRow(
            title = copy.text("streakReminderRow", language),
            isOn = engagementSettings?.streakReminderEnabled == true,
            copy = copy,
            language = language,
            notificationsEnabled = account.notificationsEnabled,
            acceptsChange = acceptsChange,
            interactionReady = categoryInteractionReady,
            opacity = categoryOpacity,
            onChange = actions.setStreakReminder,
        )
        BookclubDivider()
        NotificationCategoryRow(
            title = copy.text("newClubBookNotificationsRow", language),
            isOn = engagementSettings?.newClubBookNotificationsEnabled == true,
            copy = copy,
            language = language,
            notificationsEnabled = account.notificationsEnabled,
            acceptsChange = acceptsChange,
            interactionReady = categoryInteractionReady,
            opacity = categoryOpacity,
            onChange = actions.setNewClubBookNotifications,
        )
        BookclubDivider()
        NotificationCategoryRow(
            title = copy.text("milestoneNotificationsRow", language),
            isOn = engagementSettings?.milestoneNotificationEnabled == true,
            copy = copy,
            language = language,
            notificationsEnabled = account.notificationsEnabled,
            acceptsChange = acceptsChange,
            interactionReady = categoryInteractionReady,
            opacity = categoryOpacity,
            onChange = actions.setMilestoneNotifications,
        )
    }
}
