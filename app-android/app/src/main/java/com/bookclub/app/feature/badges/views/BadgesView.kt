package com.bookclub.app.feature.badges.views

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.feature.badges.components.*
import com.bookclub.app.feature.badges.state.*
import com.bookclub.app.ui.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BadgesView(store: BadgesStore) {
    val copy = LocalProductCopy.current.bookclubCopy(LocalAppSettings.current.language)
    val snapshot by store.snapshots.collectAsState()
    val dismiss = LocalDismiss.current
    val taskScope = LocalBookclubTaskScope.current
    val auth = LocalAuthService.current
    val accountID = remember(store) { auth.currentUser?.id }; val session = remember(store) { auth.sessionGeneration }
    fun isCurrentSession() = accountID != null && auth.currentUser?.id == accountID && auth.sessionGeneration == session
    LaunchedEffect(store) { store.loadIfNeeded() }
    DisposableEffect(store) { onDispose { if (isCurrentSession()) store.clearSelection() } }
    BookclubPage(flow = BookclubPageFlow.Page, backdrop = PageBackdrop.Achievements, isRefreshing = store.isRefreshing,
        onRefresh = { taskScope.launch { if (isCurrentSession()) store.refresh() } }) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubIconButton(Icons.AutoMirrored.Outlined.ArrowBack, copy.text("backAction"), dismiss,
                modifier = Modifier.size(BookclubSpace.tapTarget).background(BookclubThemeValues.colors.primaryFixed, CircleShape),
                tint = BookclubThemeValues.colors.onSurface, iconSize = BookclubIconSize.small)
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.inlineIconLabel)) {
                Text(copy.text("badgesTitle"), style = BookclubThemeValues.type.headlineLarge, color = BookclubThemeValues.colors.primary)
                Text(copy.text("badgesSubtitle"), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
            }
        }
        when {
            store.isInitialLoading -> BadgesLoadingState(copy.text("badgesLoading"))
            snapshot.state == BadgesLoadState.Failed && snapshot.items.isEmpty() -> BadgesFailureState(copy) { taskScope.launch { if (isCurrentSession()) store.refresh() } }
            snapshot.state == BadgesLoadState.SessionLost -> BadgesSessionLostState(copy)
            store.isSuccessfulEmpty -> BadgesEmptyState(copy)
            else -> BadgeCollection(store, copy, LocalDensity.current.fontScale)
        }
    }
    // Read selection from the collected snapshot so a tile tap recomposes this scope and opens the sheet.
    snapshot.selectedID?.let { id -> snapshot.items.firstOrNull { it.id == id } }?.let { item ->
        val close = { if (isCurrentSession() && store.selectedID == item.id) store.clearSelection() }
        ModalBottomSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            NativeSheetPresentationEffect()
            CompositionLocalProvider(LocalDismiss provides close) {
                BadgeDetailSheet(item, snapshot.families.firstOrNull { it.family == item.family }, copy)
            }
        }
    }
}
