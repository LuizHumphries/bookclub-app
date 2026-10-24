package com.bookclub.app.feature.account

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.components.BookclubSettingsGroup
import com.bookclub.app.ui.components.BookclubSettingsRow

/** Read-only reflection of the server-owned defaults (quiet hours, leaderboard). */
@Composable
internal fun ProtectionsGroup(state: BookclubUiState, copy: ProductCopy) {
    val settings = state.product.account.engagementSettings ?: return
    val language = state.language
    Column(modifier = Modifier.testTag("account.protections")) {
        BookclubSettingsGroup(copy.text("accountSectionProtections", language)) {
            BookclubSettingsRow(
                title = copy.text("protectionsQuietHoursTitle", language),
                note = copy.text("protectionsQuietHoursNote", language),
                value = copy.text(if (settings.quietHoursEnabled) "protectionsOnValue" else "protectionsOffValue", language),
                modifier = Modifier.testTag("account.protections.quiet-hours"),
            )
            BookclubDivider()
            BookclubSettingsRow(
                title = copy.text("protectionsLeaderboardTitle", language),
                note = copy.text("protectionsLeaderboardNote", language),
                value = copy.text(
                    if (settings.leaderboardParticipationEnabled) "protectionsVisibleValue" else "protectionsHiddenValue",
                    language,
                ),
                modifier = Modifier.testTag("account.protections.leaderboard"),
            )
        }
    }
}
