package com.bookclub.app.feature.clubs.invitations.components

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.core.copy.*
import com.bookclub.app.feature.clubs.invitations.models.*
import com.bookclub.app.feature.clubs.invitations.state.InvitationIssueCoordinator
import com.bookclub.app.feature.clubs.services.*
import com.bookclub.app.ui.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClubInviteSheet(clubID: String, clubName: String, service: ClubService, canIssueInvitation: Boolean) {
    val copy = LocalProductCopy.current.bookclubCopy(LocalAppSettings.current.language)
    val dismiss = LocalDismiss.current; val context = LocalContext.current; val scope = LocalBookclubTaskScope.current
    val authService = LocalAuthService.current
    val accountID = remember { authService.currentUser?.id }; val session = remember { authService.sessionGeneration }
    fun isCurrentSession() = accountID != null && authService.currentUser?.id == accountID && authService.sessionGeneration == session
    var invitation by remember { mutableStateOf<APIIssuedClubInvitation?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val issueCoordinator = remember { InvitationIssueCoordinator() }
    val sheetDismissAllowed = LocalBookclubSheetDismissAllowed.current
    SideEffect { sheetDismissAllowed?.value = issueCoordinator.canDismiss }
    DisposableEffect(sheetDismissAllowed) { onDispose { sheetDismissAllowed?.value = true } }
    BackHandler(enabled = !issueCoordinator.canDismiss) {}
    fun createInvite() {
        if (!canIssueInvitation || !isCurrentSession() || issueCoordinator.reserve() == null) return
        errorMessage = null
        scope.launch {
            try {
                val issued = issueCoordinator.execute { service.createInvitation(clubID, it) }
                if (isCurrentSession()) invitation = issued
            } catch (_: CancellationException) { return@launch }
            catch (error: Throwable) { if (isCurrentSession()) errorMessage = localizedAPIErrorMessage(error, copy, copy.text("clubInviteFailed")) }
        }
    }
    Scaffold(topBar = { CenterAlignedTopAppBar(title = { Text(copy.text("clubInviteTitle"), style = BookclubThemeValues.type.labelBold) },
        actions = { TextButton(onClick = { if (issueCoordinator.canDismiss) dismiss() }, enabled = issueCoordinator.canDismiss) { Text(copy.cancelAction) } }) }) { insets ->
        Box(Modifier.padding(insets)) {
            BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None, topPadding = BookclubSpace.s2) {
                if (!canIssueInvitation) BookclubNotice(copy.text("clubClosedNotice"), false)
                Text(copy.text("clubInviteTitle"), style = BookclubThemeValues.type.headlineLarge)
                Text(copy.text("clubInviteSubtitle"), style = BookclubThemeValues.type.bodyLarge, color = BookclubThemeValues.colors.onSurfaceVariant)
                val issued = invitation
                if (canIssueInvitation && issued != null) {
                    val payload = ClubInviteSharePayload.from(issued)
                    val hasShareURL = issued.shareUrl != null
                    BookclubCard(contentPadding = BookclubSpace.cardPaddingLg, contentSpacing = BookclubSpace.stackMd) {
                        Text(copy.text("clubInviteReady"), style = BookclubThemeValues.type.headlineSmall)
                        val label = copy.text(if (hasShareURL) "clubInviteLinkLabel" else "clubInviteTokenLabel")
                        Text(label, style = BookclubThemeValues.type.labelBold, color = BookclubThemeValues.colors.onSurfaceVariant)
                        Text(issued.shareUrl ?: issued.token, Modifier.clearAndSetSemantics { contentDescription = label }, style = BookclubThemeValues.type.labelSmall)
                        Text(copy.text(if (hasShareURL) "clubInviteLinkBody" else "clubInviteTokenBody"), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
                        BookclubButton(copy.text("clubInviteShare"), {
                            if (isCurrentSession()) {
                                val value = when (payload) { is ClubInviteSharePayload.URL -> payload.value; is ClubInviteSharePayload.Token -> payload.value }
                                val parameters = mapOf("clubName" to clubName)
                                val intent = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_SUBJECT, copy.text("clubInviteShareSubject", parameters = parameters)); putExtra(Intent.EXTRA_TEXT, copy.text("clubInviteShareMessage", parameters = parameters) + "\n" + value) }
                                context.startActivity(Intent.createChooser(intent, copy.text("clubInviteShare")))
                            }
                        }, size = BookclubButtonSize.Medium, leadingIcon = Icons.Outlined.Share)
                    }
                } else if (canIssueInvitation) BookclubCard(contentPadding = BookclubSpace.cardPaddingLg, contentSpacing = BookclubSpace.stackMd) {
                    Text(copy.text("clubInviteReady"), style = BookclubThemeValues.type.headlineSmall)
                    BookclubButton(copy.text("clubInviteCreate"), ::createInvite, size = BookclubButtonSize.Medium, isLoading = issueCoordinator.isCreating, enabled = !issueCoordinator.isCreating)
                }
                errorMessage?.let { BookclubNotice(it, true) }
            }
        }
    }
}
