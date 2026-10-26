package com.bookclub.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner

internal val LocalBookclubRouteStateOwner = staticCompositionLocalOf<ViewModelStoreOwner?> { null }

/** Whether a callback still belongs to the active native navigation entry. */
internal val LocalBookclubRouteIsCurrent = staticCompositionLocalOf<() -> Boolean> { { true } }

private class NativeRetainedRouteState(val value: Any) : ViewModel()

/** Android's navigation-entry state lifetime, corresponding to SwiftUI's retained @State. */
@Composable
internal fun <T : Any> rememberBookclubRouteState(key: String, factory: () -> T): T {
    val owner = LocalBookclubRouteStateOwner.current
    if (owner == null) return remember(key) { factory() }
    val holder = remember(owner, key) {
        ViewModelProvider(owner, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <V : ViewModel> create(modelClass: Class<V>): V {
                require(modelClass == NativeRetainedRouteState::class.java)
                return NativeRetainedRouteState(factory()) as V
            }
        })[key, NativeRetainedRouteState::class.java]
    }
    @Suppress("UNCHECKED_CAST")
    return holder.value as T
}
