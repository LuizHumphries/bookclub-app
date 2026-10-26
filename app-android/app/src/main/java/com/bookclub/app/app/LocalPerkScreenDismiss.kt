package com.bookclub.app.app

import androidx.compose.runtime.staticCompositionLocalOf

/** Adapter for SwiftUI's navigation dismissal environment on the Compose detail routes. */
internal val LocalPerkScreenDismiss = staticCompositionLocalOf<() -> Unit> {
    error("Perk-screen dismissal was not provided")
}
