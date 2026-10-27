package com.bookclub.app.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier

data class BookclubZoomScope(
    val shared: SharedTransitionScope,
    val visibility: AnimatedVisibilityScope,
    val destinationID: String? = null,
)
internal val LocalBookclubZoomScope = staticCompositionLocalOf<BookclubZoomScope?> { null }

/** The same cover ID connects a source frame to its pushed screen in the native navigation host. */
@Composable
internal fun Modifier.bookclubZoomSource(id: String, namespace: BookclubZoomScope?): Modifier {
    val scope = namespace ?: return this
    // A cover inside its own destination is the next possible source, not a second matched node.
    if (scope.destinationID == id) return this
    return with(scope.shared) {
        sharedBounds(rememberSharedContentState("bookclub.cover.$id"), scope.visibility)
    }
}

@Composable
internal fun Modifier.bookclubZoomDestination(id: String): Modifier {
    val scope = LocalBookclubZoomScope.current ?: return this
    return with(scope.shared) {
        sharedBounds(rememberSharedContentState("bookclub.cover.$id"), scope.visibility)
    }
}
