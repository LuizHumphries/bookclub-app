package com.bookclub.app.app.components

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import com.bookclub.app.ui.LocalNativeSheetPresentations

/** Waits for feature Dialog windows to yield, as the iOS UIKit presentation probe does. */
@Composable
internal fun BadgeAwardPresentationProbe(isWaiting: Boolean, onReady: () -> Unit) {
    val presentations = LocalNativeSheetPresentations.current
    val blocked = presentations?.isPresenting == true
    val view = LocalView.current
    var attached by remember(view) { mutableStateOf(view.isAttachedToWindow) }
    DisposableEffect(view) {
        val listener = object : android.view.View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: android.view.View) { attached = true }
            override fun onViewDetachedFromWindow(v: android.view.View) { attached = false }
        }
        view.addOnAttachStateChangeListener(listener)
        onDispose { view.removeOnAttachStateChangeListener(listener) }
    }
    val ready = rememberUpdatedState(onReady)
    LaunchedEffect(isWaiting, blocked, attached) {
        if (isWaiting && !blocked && attached) {
            withFrameNanos { }
            if (view.isAttachedToWindow && presentations?.isPresenting != true) ready.value()
        }
    }
}
