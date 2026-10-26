package com.bookclub.app.feature.clubs.create

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import com.bookclub.app.app.InvitationTokenPolicy
import com.bookclub.app.app.links.*
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.core.copy.clubEnterFailed
import com.bookclub.app.feature.clubs.list.components.ClubCreationLimitSheet
import com.bookclub.app.feature.clubs.models.APIClub
import com.bookclub.app.feature.library.store.LibraryStore
import com.bookclub.app.feature.library.store.acceptClubInvitation
import com.bookclub.app.feature.library.store.reload
import com.bookclub.app.feature.library.store.upsertAcceptedClub
import com.bookclub.app.ui.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EnterClubView(store: LibraryStore, initialToken: String = "", expectedIntentID: UUID? = null,
    invitationCoordinator: AppLinkCoordinator, onCancelled: () -> Unit = {},
    onRequiresAuthentication: () -> Unit = {}, onEntered: (APIClub) -> Unit) {
    val copy = LocalProductCopy.current.bookclubCopy(LocalAppSettings.current.language)
    val dismiss = LocalDismiss.current
    val accountLimits = LocalAccountCapacityLimits.current
    var token by remember { mutableStateOf(initialToken) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var manualIntentID by remember { mutableStateOf<UUID?>(null) }
    var isShowingClubLimit by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val coordinatorIntentID = expectedIntentID ?: manualIntentID
    val isRequestInFlight = invitationCoordinator.isAccepting
    val trimmedToken = token.trim()
    val valid = InvitationTokenPolicy.normalizeManualValue(trimmedToken) != null
    val canEnter = !isRequestInFlight && valid && if (coordinatorIntentID != null) {
        invitationCoordinator.isCurrentIntent(coordinatorIntentID) && invitationCoordinator.canAcceptCurrentInvitation
    } else invitationCoordinator.canAdoptManualInvitation && trimmedToken.isNotEmpty()
    val displayedErrorMessage = when {
        trimmedToken.isNotEmpty() && !valid && coordinatorIntentID == null -> copy.clubEnterFailed("INVALID_TOKEN")
        coordinatorIntentID != null && invitationCoordinator.isCurrentIntent(coordinatorIntentID) ->
            invitationCoordinator.invitationFailure?.let { copy.clubEnterFailed(it.code, it.category) } ?: when (val state = invitationCoordinator.acceptanceState) {
                is InvitationAcceptanceState.Failed -> copy.clubEnterFailed(null, InvitationFailureCategory.UnexpectedResponse)
                is InvitationAcceptanceState.Terminal -> copy.clubEnterFailed(state.code, InvitationFailureCategory.UnexpectedResponse)
                else -> errorMessage
            }
        else -> errorMessage
    }
    fun enterClub() {
        if (!valid) { errorMessage = copy.clubEnterFailed("INVALID_TOKEN"); return }
        if (!canEnter) return
        errorMessage = null
        val intentID = coordinatorIntentID ?: invitationCoordinator.adoptManualInvitation(trimmedToken)?.id?.also { manualIntentID = it } ?: return
        invitationCoordinator.acceptCurrentInvitation(intentID,
            accept = { value, mutationID -> store.acceptClubInvitation(value, mutationID) },
            reload = { store.reload(); Unit }, onRequiresAuthentication = onRequiresAuthentication,
            onAccepted = { onEntered(it); dismiss() }, upsertAcceptedClub = store::upsertAcceptedClub)
    }
    LaunchedEffect(Unit) { focus.requestFocus() }
    LaunchedEffect(invitationCoordinator.pendingInvitationIntentID, isRequestInFlight) {
        if (expectedIntentID == null && !isRequestInFlight &&
            ((manualIntentID != null && invitationCoordinator.pendingInvitationIntentID != manualIntentID) ||
                (manualIntentID == null && invitationCoordinator.pendingInvitationIntentID != null))) {
            invitationCoordinator.endManualPresentation(); dismiss()
        }
    }
    LaunchedEffect(invitationCoordinator.invitationErrorCode, coordinatorIntentID) {
        if (invitationCoordinator.invitationErrorCode == "USER_CLUB_LIMIT_REACHED" &&
            coordinatorIntentID?.let(invitationCoordinator::isCurrentIntent) == true) isShowingClubLimit = true
    }
    DisposableEffect(coordinatorIntentID) {
        onDispose { coordinatorIntentID?.let { invitationCoordinator.handleInvitationSheetDismiss(it) } }
    }
    val blocksDismissal = isRequestInFlight || invitationCoordinator.acceptanceState == InvitationAcceptanceState.AwaitingAuthentication
    val sheetDismissAllowed = LocalBookclubSheetDismissAllowed.current
    SideEffect { sheetDismissAllowed?.value = !blocksDismissal }
    DisposableEffect(sheetDismissAllowed) { onDispose { sheetDismissAllowed?.value = true } }
    BackHandler(enabled = blocksDismissal) {}
    Scaffold(topBar = {
        CenterAlignedTopAppBar(title = { Text(copy.text("clubEnterTitle"), style = BookclubThemeValues.type.labelBold) },
            actions = { TextButton(enabled = !isRequestInFlight, onClick = { onCancelled(); dismiss() }) { Text(copy.cancelAction) } })
    }) { insets ->
        Box(Modifier.padding(insets)) {
            BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None, topPadding = BookclubSpace.s2) {
                Text(copy.text("clubEnterTitle"), style = BookclubThemeValues.type.headlineLarge)
                Text(copy.text(if (initialToken.isEmpty()) "clubEnterSubtitle" else "clubInviteJoinBody"),
                    style = BookclubThemeValues.type.bodyLarge, color = BookclubThemeValues.colors.onSurfaceVariant)
                BookclubField(copy.text("clubEnterTokenLabel"), token, { token = it },
                    modifier = Modifier.focusRequester(focus), placeholder = copy.text("clubEnterTokenPlaceholder"),
                    errorMessage = displayedErrorMessage, enabled = coordinatorIntentID == null,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { enterClub() }))
                BookclubButton(copy.text(if (initialToken.isEmpty()) "clubEnterAction" else "clubInviteJoinAction"), ::enterClub,
                    modifier = Modifier.semantics { contentDescription = if (isRequestInFlight) copy.text("clubEntering") else copy.text(if (initialToken.isEmpty()) "clubEnterAction" else "clubInviteJoinAction") },
                    size = BookclubButtonSize.Medium, enabled = canEnter, isLoading = isRequestInFlight)
            }
        }
    }
    if (isShowingClubLimit) {
        ModalBottomSheet(onDismissRequest = { isShowingClubLimit = false }) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

            CompositionLocalProvider(LocalDismiss provides { isShowingClubLimit = false }) { ClubCreationLimitSheet(copy, accountLimits) }
        }
    }
}
