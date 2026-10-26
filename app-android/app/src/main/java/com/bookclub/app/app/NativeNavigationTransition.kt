package com.bookclub.app.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import com.bookclub.app.app.navigation.AppShellNavigationState
import com.bookclub.app.ui.LocalAuthService
import com.bookclub.app.ui.LocalBookclubRouteIsCurrent
import com.bookclub.app.ui.LocalBookclubRouteStateOwner
import com.bookclub.app.ui.LocalDismiss
import com.bookclub.app.ui.LocalNavigation
import com.bookclub.app.ui.components.BookclubZoomScope
import com.bookclub.app.ui.components.LocalBookclubZoomScope
import com.bookclub.app.ui.components.bookclubZoomDestination

private data class NativeNavigationEntry(val tab: AppTab, val route: AppRoute?, val id: String)

/** Compose's navigation-entry and shared-bounds adapters for SwiftUI NavigationStack/zoom. */
@Composable
internal fun NativeNavigationTransition(
    navigation: AppShellNavigationState,
    routeStates: NativeRouteStateRegistry,
    onBack: () -> Unit,
    content: @Composable (AppTab, AppRoute?) -> Unit,
) {
    val tab = navigation.selectedTab
    val path = navigation.path
    val route = path.lastOrNull()
    val navigate = LocalNavigation.current
    val entry = NativeNavigationEntry(tab, route, routeStates.screenID(tab, route))
    val transition = updateTransition(entry, label = "bookclub.navigation")
    val savedState = rememberSaveableStateHolder()
    val savedIDs = remember { mutableSetOf<String>() }
    val auth = LocalAuthService.current
    val session = auth.sessionGeneration
    SharedTransitionLayout {
        val sharedScope = this
        transition.AnimatedContent(contentKey = { it.id }, transitionSpec = {
            if (initialState.tab != targetState.tab) EnterTransition.None togetherWith ExitTransition.None
            else fadeIn() togetherWith fadeOut()
        }) { screen ->
            val visibilityScope = this
            savedIDs.add(screen.id)
            savedState.SaveableStateProvider(screen.id) {
                CompositionLocalProvider(
                    LocalBookclubRouteStateOwner provides routeStates.owner(screen.tab, screen.route),
                    LocalBookclubRouteIsCurrent provides {
                        auth.sessionGeneration == session && screen.route === navigation.path.lastOrNull() && screen.tab == navigation.selectedTab
                    },
                    LocalBookclubZoomScope provides BookclubZoomScope(sharedScope, visibilityScope, (screen.route as? AppRoute.PersonalBook)?.userBookId),
                    LocalDismiss provides {
                        if (auth.sessionGeneration == session && screen.route === navigation.path.lastOrNull() && screen.tab == navigation.selectedTab) onBack()
                    },
                    LocalNavigation provides { destination ->
                        if (auth.sessionGeneration == session && screen.route === navigation.path.lastOrNull() && screen.tab == navigation.selectedTab) navigate(destination)
                    },
                ) {
                    val destination = (screen.route as? AppRoute.PersonalBook)?.userBookId
                    val modifier = if (destination == null) Modifier else Modifier.bookclubZoomDestination(destination)
                    Box(modifier.fillMaxSize()) { content(screen.tab, screen.route) }
                }
            }
        }
    }
    // Outgoing screens keep their actual @State equivalent through the native exit animation.
    LaunchedEffect(transition.currentState, transition.targetState, path) {
        if (transition.currentState == transition.targetState) {
            val retained = path.mapTo(mutableSetOf(routeStates.screenID(tab, null))) { routeStates.screenID(tab, it) }
            savedIDs.filterNot(retained::contains).toList().forEach {
                savedState.removeState(it)
                savedIDs.remove(it)
            }
            routeStates.retain(tab, path)
        }
    }
}
