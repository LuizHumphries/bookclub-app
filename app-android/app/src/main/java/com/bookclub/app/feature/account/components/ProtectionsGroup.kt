package com.bookclub.app.feature.account.components

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.settings.EngagementSettings
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.components.BookclubSettingsGroup
import com.bookclub.app.ui.components.BookclubSettingsRow

/** Read-only reflection of the server-owned defaults (quiet hours, leaderboard). */
@Composable
internal fun ProtectionsGroup(copy: BookclubCopy, settings: EngagementSettings) {
    Column(modifier = Modifier.testTag("account.protections")) {
        BookclubSettingsGroup(copy.text("accountSectionProtections")) {
            BookclubSettingsRow(
                title = copy.text("protectionsQuietHoursTitle"),
                note = copy.text("protectionsQuietHoursNote"),
                value = copy.text(if (settings.quietHoursEnabled) "protectionsOnValue" else "protectionsOffValue"),
                modifier = Modifier.testTag("account.protections.quiet-hours"),
            )
            BookclubDivider()
            BookclubSettingsRow(
                title = copy.text("protectionsLeaderboardTitle"),
                note = copy.text("protectionsLeaderboardNote"),
                value = copy.text(
                    if (settings.leaderboardParticipationEnabled) "protectionsVisibleValue" else "protectionsHiddenValue",
                ),
                modifier = Modifier.testTag("account.protections.leaderboard"),
            )
        }
    }
}
