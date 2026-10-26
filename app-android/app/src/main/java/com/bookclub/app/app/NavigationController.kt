package com.bookclub.app.app

import com.bookclub.app.app.navigation.AppShellNavigationState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.feature.badges.state.BadgesStore
import kotlinx.coroutines.flow.update

/** Native auth/presentation adapter; feature requests and Club commands stay with their owners. */
internal class NavigationController(
    private val store: SessionStore,
    private val copy: ProductCopy,
    private val badges: BadgesStore,
    private val navigation: AppShellNavigationState,
    private val onRouteOpened: (AppRoute) -> Unit,
    private val onLeavingAuth: () -> Boolean,
) {
    fun navigate(route: AppRoute) {
        val previous = store.mutableState.value
        val changed = route != previous.authRoute
        val abandonedReset = if (changed) onLeavingAuth() else false
        store.mutableState.update { current ->
            val verified = route == AppRoute.SignIn && current.authRoute is AppRoute.VerifyEmail &&
                current.form.message != null && !current.form.messageIsError
            current.copy(authRoute = route, form = when {
                verified -> current.form.copy(isSubmitting = false, invalidField = null,
                    message = copy.text("verificationSignInSuccess", current.language), messageIsError = false)
                !changed -> current.form.copy(isSubmitting = false, invalidField = null)
                else -> current.form.leavingScreen().let { if (abandonedReset) it.copy(isSubmitting = false) else it }
            })
        }
    }

    fun openDetail(route: AppRoute) {
        badges.clearSelection()
        if (route is AppRoute.PersonalBook) navigation.open(route.userBookId)
        else if (navigation.path.lastOrNull() != route) navigation.path = navigation.path + route
        onRouteOpened(route)
    }

    fun closeDetail() {
        badges.clearSelection()
        navigation.path = navigation.path.dropLast(1)
    }

}
