package com.bookclub.app.feature.account.components

import androidx.compose.foundation.background
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.push.state.PushSettingsModel
import com.bookclub.app.ui.LocalAppSettings
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

@Composable
internal fun NotificationsGroup(copy: BookclubCopy, model: PushSettingsModel) {
    val settings = LocalAppSettings.current
    val ready = model.engagementSettings != null && !model.isUpdating && !model.isLoading && !model.isSignOutInProgress
    val accepts = model.notificationsEnabled && model.engagementSettings != null
    val opacity = if (model.notificationsEnabled) BookclubLayout.fullAlpha else BookclubLayout.notificationCategoriesDisabledAlpha
    BookclubSettingsGroup(copy.text("accountSectionNotifications")) {
        BookclubSettingsRow(title = copy.text("notificationsRow"), enabled = ready,
            onClick = { model.setNotificationsEnabled(!model.notificationsEnabled, settings.language) },
            modifier = Modifier.background(BookclubThemeValues.colors.primaryTint08).semantics {
                stateDescription = copy.text(if (model.notificationsEnabled) "notificationsOnValue" else "notificationsOffValue")
            }, trailing = { Switch(checked = model.notificationsEnabled, onCheckedChange = null,
                enabled = ready, modifier = Modifier.clearAndSetSemantics { }) })
        BookclubDivider()
        NotificationCategoryRow(copy.text("streakReminderRow"), model.engagementSettings?.streakReminderEnabled == true,
            copy, model.notificationsEnabled, accepts, ready, opacity, { model.setStreakReminder(it, settings.language) })
        BookclubDivider()
        NotificationCategoryRow(copy.text("newClubBookNotificationsRow"), model.engagementSettings?.newClubBookNotificationsEnabled == true,
            copy, model.notificationsEnabled, accepts, ready, opacity, { model.setNewClubBookNotifications(it, settings.language) })
        BookclubDivider()
        NotificationCategoryRow(copy.text("milestoneNotificationsRow"), model.engagementSettings?.milestoneNotificationEnabled == true,
            copy, model.notificationsEnabled, accepts, ready, opacity, { model.setMilestoneNotifications(it, settings.language) })
    }
}
