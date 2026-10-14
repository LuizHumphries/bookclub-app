package com.bookclub.app.feature.streak

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun StreakHistoryUnavailable(copy: ProductCopy, language: ProductLanguage, actions: BookclubActions) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
    ) {
        Text(
            copy.text("streakHistoryUnavailableTitle", language),
            modifier = Modifier.testTag("home.streak.unavailable"),
            style = BookclubThemeValues.type.labelBold,
            color = BookclubThemeValues.colors.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            copy.text("streakHistoryUnavailableBody", language),
            style = BookclubThemeValues.type.labelSmall,
            color = BookclubThemeValues.colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Box(
            Modifier
                .defaultMinSize(BookclubSpace.minimumTouchTarget, BookclubSpace.minimumTouchTarget)
                .testTag("home.streak.retry")
                .semantics { role = Role.Button }
                .clickable { actions.retryStreak() },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                copy.text("streakCalendarRetry", language),
                style = BookclubThemeValues.type.labelBold,
                color = BookclubThemeValues.colors.primary,
            )
        }
    }
}
