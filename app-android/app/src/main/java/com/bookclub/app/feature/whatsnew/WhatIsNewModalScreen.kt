package com.bookclub.app.feature.whatsnew

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.theme.BookclubChangelogMetric
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
fun WhatIsNewModalScreen(
    copy: ProductCopy,
    language: ProductLanguage,
    step: Int,
    isAcknowledging: Boolean,
    errorMessage: String?,
    onStepChanged: (Int) -> Unit,
    onAcknowledge: () -> Unit,
) {
    val colors = BookclubThemeValues.colors
    val steps = whatIsNewSteps
    val page = steps[step.coerceIn(0, steps.lastIndex)]
    val isLast = page == steps.last()

    // foundations.md grants this surface one entrance, because a reader meets it once per
    // release rather than forty times a day: the card rises, the art drifts into focus a beat
    // later, and the copy and footer follow in even 80ms steps off the same curve. When the
    // platform's animations are off, every stage starts already settled.
    val progress = rememberWhatIsNewEntranceProgress()
    fun stage(step: Int): Float = stageProgress(progress, step)
    val scrimColor = colors.onSurface
    val scrimStage = scrimProgress(progress)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(color = scrimColor, alpha = BookclubLayout.sheetScrimAlpha * scrimStage)
            },
        contentAlignment = Alignment.Center,
    ) {
        val cardShape = RoundedCornerShape(BookclubChangelogMetric.modalRadius)
        val cardStage = stage(0)
        Surface(
            modifier = Modifier
                .fillMaxWidth(BookclubChangelogMetric.modalWidthFraction)
                .fillMaxHeight(BookclubChangelogMetric.modalHeightFraction)
                // The card carries only the slowest, simplest part of the arrival: it rises a
                // little and settles. Everything inside it is staged against the same curve.
                .graphicsLayer {
                    alpha = cardStage
                    val settle = BookclubChangelogMetric.entranceCardScale +
                        (1f - BookclubChangelogMetric.entranceCardScale) * cardStage
                    scaleX = settle
                    scaleY = settle
                    translationY = BookclubChangelogMetric.entranceCardRise.toPx() * (1f - cardStage)
                }
                // The card reads as a raised object through its own shadow plus a single
                // under-edge slipped below it — never through a border around the surface.
                .drawBehind {
                    drawRoundRect(
                        color = colors.primary.copy(alpha = BookclubChangelogMetric.underEdgeOpacity),
                        topLeft = Offset(0f, BookclubChangelogMetric.underEdgeOffset.toPx()),
                        size = Size(size.width, size.height),
                        cornerRadius = CornerRadius(BookclubChangelogMetric.modalRadius.toPx()),
                        style = Stroke(BookclubChangelogMetric.underEdgeStroke.toPx()),
                    )
                },
            shape = cardShape,
            color = colors.surfaceContainerLowest,
            shadowElevation = BookclubChangelogMetric.modalElevation,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(page, isAcknowledging) {
                        if (isAcknowledging) return@pointerInput
                        val threshold = BookclubChangelogMetric.swipeThreshold.toPx()
                        var travelled = 0f
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { _, amount -> travelled += amount },
                            onDragEnd = {
                                when {
                                    travelled < -threshold && page.index < steps.lastIndex ->
                                        onStepChanged(page.index + 1)
                                    travelled > threshold && page.index > 0 ->
                                        onStepChanged(page.index - 1)
                                }
                                travelled = 0f
                            },
                            onDragCancel = { travelled = 0f },
                        )
                    },
            ) {
                WhatIsNewPage(
                    step = page,
                    copy = copy,
                    language = language,
                    errorMessage = errorMessage,
                    stage = ::stage,
                    modifier = Modifier.weight(1f),
                )
                WhatIsNewFooter(
                    page = page,
                    copy = copy,
                    language = language,
                    isAcknowledging = isAcknowledging,
                    stage = stage(BookclubChangelogMetric.entranceFooterStep),
                    // Dismiss is an answer, not an escape: it writes the same
                    // acknowledgement as finishing, so this release never returns.
                    onRetreat = {
                        if (page == WhatIsNewStep.Intro) onAcknowledge() else onStepChanged(page.index - 1)
                    },
                    onAdvance = {
                        if (isLast) onAcknowledge() else onStepChanged(page.index + 1)
                    },
                )
            }
        }
    }
}
