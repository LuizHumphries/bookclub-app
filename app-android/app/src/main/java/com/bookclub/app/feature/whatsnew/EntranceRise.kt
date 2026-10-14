package com.bookclub.app.feature.whatsnew

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.bookclub.app.ui.theme.BookclubChangelogMetric

/** A line of copy joining the arrival: it lifts into place and fades up, nothing else. */
internal fun Modifier.entranceRise(stage: Float): Modifier = graphicsLayer {
    alpha = stage
    translationY = BookclubChangelogMetric.entranceCopyRise.toPx() * (1f - stage)
}
