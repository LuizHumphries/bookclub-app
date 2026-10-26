package com.bookclub.app.app

import android.content.Intent
import com.bookclub.app.feature.push.models.PushDestination
import com.bookclub.app.feature.push.models.PushPayload
import com.bookclub.app.app.links.stageInvitation
import com.bookclub.app.app.navigation.AppShellNavigationState
import com.bookclub.app.feature.home.HomeRoute

/**
 * Native Intent/push adapter. Invitation identity, authentication handoff and request
 * ownership belong solely to app.links.AppLinkCoordinator.
 */
internal class NativeAppLinkAdapter(
    private val store: SessionStore,
    private val invitationCoordinator: com.bookclub.app.app.links.AppLinkCoordinator,
    private val state: AppLinkState,
    private val navigation: AppShellNavigationState,
    host: AppLinkHost,
) : AppLinkHost by host {
    private val mutableState = store.mutableState

    private var pendingPush: PushDestination? by state::pendingPush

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
                        invitationCoordinator.stageInvitation(link.token)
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

    fun openInvitation(token: String) { invitationCoordinator.stageInvitation(token) }

    fun openPush(destination: PushDestination) {
        when (destination) {
            PushDestination.Home -> navigation.selectTab(AppTab.Home)
            is PushDestination.Club -> navigation.navigate(HomeRoute.Club(destination.clubId))
            is PushDestination.ClubBook -> {
                if (destination.clubId in navigation.departedClubIDs) return
                navigation.selectedTab = AppTab.Clubs
                navigation.path = listOf(AppRoute.Club(destination.clubId), AppRoute.ClubBook(destination.clubId, destination.clubBookId))
            }
            is PushDestination.UserBook -> {
                navigation.selectedTab = AppTab.Library
                navigation.open(destination.userBookId)
            }
        }
    }
}
