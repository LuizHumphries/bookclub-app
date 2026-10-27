package com.bookclub.app.feature.streak

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.streak.components.*
import com.bookclub.app.feature.streak.models.CalendarDay
import com.bookclub.app.feature.streak.store.StreakStore
import com.bookclub.app.ui.LocalDismiss
import com.bookclub.app.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StreakCalendarSection(store: StreakStore, copy: BookclubCopy, language: ProductLanguage,
    onSelectDay: ((CalendarDay) -> Unit)? = null) {
    var isShowingInfo by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().testTag("home.streak.section"), verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                Text(copy.text("streakCalendarTitle"), Modifier.weight(1f).semantics { heading() }.testTag("home.streak.title"),
                    style = BookclubThemeValues.type.headlineLarge, color = BookclubThemeValues.colors.onSurface)
                IconButton({ isShowingInfo = true }, Modifier.size(BookclubSpace.tapTarget).testTag("home.streak.info")) {
                    Icon(Icons.Outlined.Info, copy.text("streakInfoLabel"), Modifier.size(BookclubIconSize.medium), tint = BookclubThemeValues.colors.onSurfaceVariant)
                }
            }
        }
        StreakCalendarCard(store, copy, language, onSelectDay)
    }
    if (isShowingInfo) ModalBottomSheet(onDismissRequest = { isShowingInfo = false }, modifier = Modifier.semantics { testTagsAsResourceId = true }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

        CompositionLocalProvider(LocalDismiss provides { isShowingInfo = false }) { StreakInfoSheet(copy) }
    }
}
