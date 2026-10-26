package com.bookclub.app.app

import com.bookclub.app.feature.push.models.PushDestination

/** Native push destination waiting for authentication; invitations have their typed coordinator. */
internal class AppLinkState {
    var pendingPush: PushDestination? = null
}
