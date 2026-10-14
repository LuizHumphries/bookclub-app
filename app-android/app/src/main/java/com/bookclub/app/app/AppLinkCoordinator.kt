package com.bookclub.app.app

import android.content.Intent
import com.bookclub.app.feature.push.models.PushDestination
import com.bookclub.app.feature.push.models.PushPayload
import kotlinx.coroutines.flow.update

/**
 * Owns deep-link and push-destination handling plus the pending/queued invitation state that
 * survives sign-out and session expiry. Cross-feature calls go through [AppLinkHost].
 */
internal class AppLinkCoordinator(
    private val store: SessionStore,
    private val mutationIntents: MutationIntentStore,
    private val state: AppLinkState,
    host: AppLinkHost,
) : AppLinkHost by host {
    private val mutableState = store.mutableState

    private var pendingPush: PushDestination? by state::pendingPush
    private var pendingInvitationToken: String? by state::pendingInvitationToken
    private var queuedInvitationToken: String? by state::queuedInvitationToken

    fun handleIntent(intent: Intent?) {
        val rawLink = intent?.dataString
        if (rawLink != null) {
            when (val link = AppLinkParser(com.bookclub.app.BuildConfig.APP_LINK_BASE_URL).parse(rawLink)) {
                is DeepLinkDestination.VerifyEmail -> confirmEmail(link.token)
                is DeepLinkDestination.PasswordReset -> openPasswordReset(link.token)
                is DeepLinkDestination.ClubInvitation -> {
                    val current = mutableState.value
                    if (current.session is SessionState.Authenticated) {
                        openInvitation(link.token)
                    } else {
                        pendingInvitationToken = link.token
                        backToLanding()
                    }
                }
                null -> Unit
            }
        }

        PushPayload.fromIntent(intent)?.destination?.let { destination ->
            val current = mutableState.value
            if (current.session is SessionState.Authenticated) openPush(destination)
            else pendingPush = destination
        }
    }

    fun openInvitation(token: String) {
        val beforePresentation = mutableState.value
        val currentSheet = beforePresentation.product.sheet
        if (currentSheet != null && currentSheet != ProductSheet.EnterClub) {
            queuedInvitationToken = token
            return
        }
        val previousToken = beforePresentation.product.clubs.invitationToken
        if (previousToken == token && currentSheet == ProductSheet.EnterClub) return
        if (previousToken.isNotBlank() && previousToken != token) {
            mutationIntents.abandon(invitationAcceptIntent(previousToken))
            state.invitationAuthenticationHandoffs.remove(previousToken)
        }
        mutableState.update { current ->
            current.copy(
                selectedTab = AppTab.Clubs,
                detailRoute = null,
                detailBackStack = emptyList(),
                product = current.product.copy(
                    clubs = current.product.clubs.copy(
                        invitationToken = token,
                        invitationIsInbound = true,
                        invitationIntentId = current.product.clubs.invitationIntentId + 1L,
                        invitationError = null,
                    ),
                    sheet = ProductSheet.EnterClub,
                    sheetBackStack = emptyList(),
                ),
            )
        }
    }

    fun presentQueuedInvitationIfPossible() {
        if (mutableState.value.product.sheet != null) return
        val token = queuedInvitationToken ?: return
        queuedInvitationToken = null
        openInvitation(token)
    }

    fun openPush(destination: PushDestination) {
        when (destination) {
            PushDestination.Home -> {
                discardSettingsReturn()
                mutableState.update { current ->
                current.copy(
                    selectedTab = AppTab.Home,
                    detailRoute = null,
                    detailBackStack = emptyList(),
                )
                }
            }
            is PushDestination.Club -> openDetail(AppRoute.Club(destination.clubId))
            is PushDestination.ClubBook -> openDetail(
                AppRoute.ClubBook(destination.clubId, destination.clubBookId)
            )
            is PushDestination.UserBook -> {
                mutableState.update { it.copy(selectedTab = AppTab.Library) }
                openDetail(AppRoute.PersonalBook(destination.userBookId))
            }
        }
    }
}
