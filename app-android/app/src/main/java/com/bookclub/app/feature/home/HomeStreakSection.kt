package com.bookclub.app.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.app.StreakUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.streak.HomeStreakCalendar
import com.bookclub.app.feature.streak.StreakDayLogSheet
import com.bookclub.app.feature.streak.StreakInfoSheet
import com.bookclub.app.feature.streak.streakProfileZone
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import java.time.LocalDate
import com.bookclub.app.core.product.library.LibraryEntry

/** Home's own streak section: the flame header, then the calendar in its tier frame. */
@Composable
internal fun HomeStreakSection(
    streak: StreakUiState,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    entries: List<com.bookclub.app.core.product.library.LibraryEntry> = emptyList(),
) {
    if (!streak.showsCalendar) return
    var infoOpen by remember { mutableStateOf(false) }
    // The day the reader tapped; the drawer logs reading for it (never a future day).
    var dayLog by remember { mutableStateOf<LocalDate?>(null) }
    Column(
        modifier = Modifier.fillMaxWidth().testTag("home.streak.section"),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
        ) {
            Text(
                copy.text("streakCalendarTitle", language),
                modifier = Modifier.weight(1f).semantics { heading() }.testTag("home.streak.title"),
                style = BookclubThemeValues.type.headlineLarge,
                color = BookclubThemeValues.colors.onSurface,
            )
            // The reading-volume key lives behind this button instead of under the grid.
            IconButton(
                onClick = { infoOpen = true },
                modifier = Modifier.size(BookclubSpace.minimumTouchTarget).testTag("home.streak.info"),
            ) {
                Icon(
                    Icons.Outlined.Info,
                    contentDescription = copy.text("streakInfoLabel", language),
                    tint = BookclubThemeValues.colors.onSurfaceVariant,
                    modifier = Modifier.size(BookclubIconSize.medium),
                )
            }
        }
        HomeStreakCalendar(streak, copy, language, actions, onSelectDay = { dayLog = it })
    }
    dayLog?.let { day ->
        StreakDayLogSheet(
            day, streak.today, entries, copy, language, actions,
            profileZone = streakProfileZone(streak.stats?.timeZone),
        ) { dayLog = null }
    }
    if (infoOpen) {
        StreakInfoSheet(copy, language) { infoOpen = false }
    }
}
