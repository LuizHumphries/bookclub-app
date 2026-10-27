package com.bookclub.app.ui

import androidx.compose.runtime.*

/** Native window bookkeeping, corresponding to UIKit's presentedViewController inspection. */
internal class NativeSheetPresentations {
    private val presentations = mutableSetOf<Any>()
    var isPresenting by mutableStateOf(false)
        private set
    fun presented(token: Any) { presentations.add(token); isPresenting = true }
    fun dismissed(token: Any) { presentations.remove(token); isPresenting = presentations.isNotEmpty() }
}

internal val LocalNativeSheetPresentations = staticCompositionLocalOf<NativeSheetPresentations?> { null }

/** Registers a native presentation until its owning content leaves composition. */
@Composable
internal fun NativeSheetPresentationEffect() {
    val presentations = LocalNativeSheetPresentations.current
    DisposableEffect(presentations) {
        val token = Any()
        presentations?.presented(token)
        onDispose { presentations?.dismissed(token) }
    }
}
