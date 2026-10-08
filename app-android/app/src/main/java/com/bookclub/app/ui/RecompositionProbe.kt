package com.bookclub.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Test seam: a runtime test provides a sink here and reads how many times each probed composable
 * body actually re-executed. Null in production, so a probe costs one local read and nothing else.
 */
internal val LocalRecompositionProbe = staticCompositionLocalOf<((String) -> Unit)?> { null }

/**
 * Call as the first statement of a composable body; it counts that body's executions. Inline so the
 * probe itself is never skipped (a skippable probe with a constant name would only count the first run).
 */
@Composable
internal inline fun RecompositionProbe(name: String) {
    val sink = LocalRecompositionProbe.current ?: return
    SideEffect { sink(name) }
}
