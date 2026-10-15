package com.bookclub.app.app

/** Cross-feature calls [AppLinkCoordinator] needs, wired by the composition root. */
internal interface AppLinkHost {
    fun confirmEmail(token: String)

    fun openPasswordReset(token: String)

    fun backToLanding()

    fun openDetail(route: AppRoute)

    fun discardSettingsReturn()
}
