package com.bookclub.app.feature.sharedreading.components

import com.bookclub.app.feature.clubs.services.contract.SharedReadingRoundState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun SharedReadingRoundCard(
    state: SharedReadingRoundState,
    title: String,
    deadlineText: String,
    copy: BookclubCopy,
    content: @Composable () -> Unit,
) {
    BookclubCard {
        Text(
            when (state) {
                SharedReadingRoundState.Active -> copy.text("sharedReadingNow")
                SharedReadingRoundState.Scheduled -> copy.text("sharedReadingStartsSoon")
                else -> copy.text("sharedReadingStateUnavailable")
            },
            color = BookclubThemeValues.colors.primary,
        )
        Text(
            title,
            style = BookclubThemeValues.type.headlineSmall,
        )
        Text(
            deadlineText,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        content()
    }
}
