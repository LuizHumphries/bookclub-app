package com.bookclub.app.app

import com.bookclub.app.feature.push.models.PushDestination

/**
 * Link and push destinations waiting for an authenticated session, shared by
 * [AppLinkCoordinator], [AuthSessionLifecycle] and the invitation and navigation hosts.
 * Plain state only; it has no behavior of its own.
 */
internal class AppLinkState {
    var pendingPush: PushDestination? = null
    var pendingInvitationToken: String? = null
    var queuedInvitationToken: String? = null
    val invitationAuthenticationHandoffs = mutableSetOf<String>()
}
