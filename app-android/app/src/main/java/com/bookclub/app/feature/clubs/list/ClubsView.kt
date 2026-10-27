package com.bookclub.app.feature.clubs.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.links.*
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.feature.clubs.create.EnterClubView
import com.bookclub.app.feature.clubs.list.components.*
import com.bookclub.app.feature.clubs.models.APIClub
import com.bookclub.app.feature.library.store.LibraryStore
import com.bookclub.app.feature.library.store.loadIfNeeded
import com.bookclub.app.feature.library.store.reload
import com.bookclub.app.feature.library.store.consumeClubJoinFeedback
import com.bookclub.app.ui.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClubsView(store: LibraryStore, invitationCoordinator: AppLinkCoordinator,
    onRequiresAuthentication: () -> Unit = {}, onEntered: (APIClub) -> Unit = {}) {
    val copy = LocalProductCopy.current.bookclubCopy(LocalAppSettings.current.language)
    val navigate = LocalNavigation.current
    val toasts = LocalBookclubToasts.current
    val state by store.state.collectAsState()
    val scope = rememberCoroutineScope()
    val enterClubPresentation = rememberBookclubRouteState("clubs-enter-presentation") { mutableStateOf(false) }
    var isShowingEnterClub by enterClubPresentation
    LaunchedEffect(store) { store.loadIfNeeded() }
    Box(Modifier.fillMaxSize()) {
        BookclubPage(flow = BookclubPageFlow.Page, backdrop = PageBackdrop.None, topPadding = BookclubSpace.zero) {
            Text(copy.text("clubsTitle"), style = BookclubThemeValues.type.headlineLarge)
            when {
                state.clubs.isEmpty() && state.isInitialLoad -> ClubsLoadingState(copy.text("clubsLoading"))
                state.clubs.isEmpty() && state.loadFailed -> BookclubEmptyState(
                    title = copy.text("clubsLoadFailed"), body = copy.text("clubLoadFailed"), icon = Icons.Outlined.WifiOff,
                    accent = BookclubThemeValues.accents.sunset, action = copy.text("clubRetry"),
                    onAction = { scope.launch { store.reload() } })
                state.clubs.isEmpty() -> BookclubEmptyState(
                    title = copy.text("noClubsTitle"), body = copy.text("noClubsBody"), icon = Icons.Outlined.Groups,
                    accent = BookclubThemeValues.accents.lagoon, action = copy.text("clubsCreateAction"),
                    onAction = { navigate(AppRoute.CreateClub) })
                else -> Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
                    state.clubs.forEach { club ->
                        val interaction = remember(club.id) { MutableInteractionSource() }
                        Box(Modifier.clickable(interactionSource = interaction, indication = null) { navigate(AppRoute.Club(club.id)) }) {
                            ClubRow(club, copy, state.clubJoinFeedback?.takeIf { it.clubID == club.id }?.token) { token ->
                                state.clubJoinFeedback?.takeIf { it.token == token }?.let(store::consumeClubJoinFeedback)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(BookclubSpace.bottomContentInset))
        }
        Box(Modifier.align(Alignment.BottomEnd).padding(end = BookclubSpace.containerMargin,
            top = BookclubSpace.gutter, bottom = BookclubSpace.stackSm)) {
            ClubsFloatingActions(copy, LocalDensity.current.fontScale, { isShowingEnterClub = true })
        }
    }
    if (isShowingEnterClub) {
        DisposableEffect(invitationCoordinator) {
            invitationCoordinator.beginManualPresentation()
            onDispose { invitationCoordinator.endManualPresentation() }
        }
        fun cancel() {
            invitationCoordinator.pendingInvitationIntentID?.let { invitationCoordinator.handleInvitationSheetDismiss(it) }
            invitationCoordinator.endManualPresentation()
        }
        val dismissAllowed = remember { mutableStateOf(true) }
        ModalBottomSheet(onDismissRequest = { if (dismissAllowed.value) { cancel(); isShowingEnterClub = false } },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { it != SheetValue.Hidden || dismissAllowed.value })) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

            CompositionLocalProvider(LocalBookclubSheetDismissAllowed provides dismissAllowed, LocalDismiss provides { isShowingEnterClub = false }) {
                EnterClubView(store = store, invitationCoordinator = invitationCoordinator,
                    onCancelled = ::cancel,
                    onRequiresAuthentication = {
                        invitationCoordinator.releaseManualPresentationForAuthentication(); onRequiresAuthentication()
                    }, onEntered = { club ->
                        invitationCoordinator.endManualPresentation()
                        toasts.show(copy.text("clubJoinedToast", parameters = mapOf("clubName" to club.visibleName(copy.text("clubRestrictedFallback")))))
                        onEntered(club)
                    })
            }
        }
    }
}
