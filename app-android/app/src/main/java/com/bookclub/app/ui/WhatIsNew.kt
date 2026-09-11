package com.bookclub.app.ui

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.bookclub.app.R
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.theme.BookclubChangelogMetric
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubMotion
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/**
 * The five beats of release v1. The first is an invitation rather than a feature, so its footer
 * reads Dismiss / Check updates; the rest read Back / Next, and the last one Back / Done.
 */
private enum class WhatIsNewStep {
    Intro,
    Notes,
    Join,
    Notifications,
    Rules,
    ;

    val index: Int get() = ordinal
}

private val steps = WhatIsNewStep.entries

@Composable
fun WhatIsNewModal(
    copy: ProductCopy,
    language: ProductLanguage,
    step: Int,
    isAcknowledging: Boolean,
    errorMessage: String?,
    onStepChanged: (Int) -> Unit,
    onAcknowledge: () -> Unit,
) {
    val colors = BookclubThemeValues.colors
    val page = steps[step.coerceIn(0, steps.lastIndex)]
    val isLast = page == steps.last()

    // foundations.md grants this surface one entrance, because a reader meets it once per
    // release rather than forty times a day: the card rises, the art drifts into focus a beat
    // later, and the copy and footer follow in even 80ms steps off the same curve. When the
    // platform's animations are off, every stage starts already settled.
    val animate = shouldAnimateChangelogEntrance()
    val entrance = remember(animate) { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(animate) {
        if (animate) {
            entrance.animateTo(
                targetValue = 1f,
                // The driver is linear and covers the last stage's tail; the curve is applied
                // per stage, so every element travels the same 900ms shape, just later.
                animationSpec = tween(
                    durationMillis = changelogEntranceTimelineMillis,
                    easing = LinearEasing,
                ),
            )
        }
    }
    val progress = entrance.value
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
                // Transparent page art painted straight onto the card: it bleeds through the top
                // corners and dissolves in alpha at its lower edge, so the two fuse.
                val artStage = stage(BookclubChangelogMetric.entranceArtStep)
                Image(
                    painter = painterResource(artworkFor(page, language)),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(BookclubChangelogMetric.artworkAspect)
                        // The devices drift down into focus rather than snapping in at full
                        // size: the art is the page's subject, so it gets the room to move.
                        .graphicsLayer {
                            alpha = artStage
                            val settle = BookclubChangelogMetric.entranceArtScale -
                                (BookclubChangelogMetric.entranceArtScale - 1f) * artStage
                            scaleX = settle
                            scaleY = settle
                            transformOrigin = TransformOrigin(0.5f, 0f)
                            translationY =
                                -BookclubChangelogMetric.entranceArtRise.toPx() * (1f - artStage)
                        },
                    contentScale = ContentScale.FillWidth,
                )

                // The art's height follows the card's width, so on a short screen the copy is
                // what must yield. It scrolls rather than being cut off mid-sentence.
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = BookclubSpace.cardPaddingLg,
                            end = BookclubSpace.cardPaddingLg,
                            bottom = BookclubSpace.relatedSiblings,
                        ),
                    verticalArrangement = Arrangement.spacedBy(BookclubSpace.sectionContent),
                ) {
                    Text(
                        copy.text("changelogTitle", language) + " · " + copy.text(
                            "changelogStepCounter",
                            language,
                            parameters = mapOf(
                                "step" to (page.index + 1).toString(),
                                "total" to steps.size.toString(),
                            ),
                        ),
                        style = BookclubThemeValues.type.labelBold.copy(letterSpacing = 1.4.sp),
                        color = colors.primary,
                        modifier = Modifier.entranceRise(stage(BookclubChangelogMetric.entranceCopyStep)),
                    )
                    Text(
                        copy.text(page.titleKey, language),
                        style = BookclubThemeValues.type.headlineMedium,
                        color = colors.onSurface,
                        modifier = Modifier.entranceRise(stage(BookclubChangelogMetric.entranceCopyStep + 1)),
                    )
                    Text(
                        copy.text(page.bodyKey, language),
                        style = BookclubThemeValues.type.bodyMedium,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.entranceRise(stage(BookclubChangelogMetric.entranceCopyStep + 2)),
                    )
                    if (errorMessage != null) {
                        Text(
                            errorMessage,
                            style = BookclubThemeValues.type.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = colors.error,
                        )
                    }
                }

                val footerStage = stage(BookclubChangelogMetric.entranceFooterStep)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = footerStage
                            translationY = BookclubChangelogMetric.entranceFooterRise.toPx() *
                                (1f - footerStage)
                        }
                        .padding(
                            start = BookclubSpace.cardPaddingLg,
                            end = BookclubSpace.cardPaddingLg,
                            bottom = BookclubSpace.cardPaddingLg,
                        ),
                    verticalArrangement = Arrangement.spacedBy(BookclubSpace.relatedSiblings),
                ) {
                    // A filling bar, not dots: it says how much of the tour is left.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clearAndSetSemantics { },
                        horizontalArrangement = Arrangement.spacedBy(BookclubChangelogMetric.progressGap),
                    ) {
                        steps.forEach { item ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(BookclubChangelogMetric.progressHeight)
                                    .clip(RoundedCornerShape(BookclubChangelogMetric.progressHeight))
                                    .background(
                                        if (item.index <= page.index) colors.primary else colors.surfaceContainerHigh
                                    ),
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(BookclubChangelogMetric.footerGap)) {
                        BookclubButton(
                            label = copy.text(
                                if (page == WhatIsNewStep.Intro) "changelogDismiss" else "changelogBack",
                                language,
                            ),
                            onClick = {
                                // Dismiss is an answer, not an escape: it writes the same
                                // acknowledgement as finishing, so this release never returns.
                                if (page == WhatIsNewStep.Intro) onAcknowledge() else onStepChanged(page.index - 1)
                            },
                            modifier = Modifier.weight(BookclubChangelogMetric.secondaryWeight),
                            variant = BookclubButtonVariant.Ghost,
                            size = BookclubButtonSize.Large,
                            enabled = !isAcknowledging,
                            isLoading = isAcknowledging && page == WhatIsNewStep.Intro,
                        )
                        BookclubButton(
                            label = copy.text(
                                when {
                                    page == WhatIsNewStep.Intro -> "changelogCheckUpdates"
                                    isLast -> "changelogComplete"
                                    else -> "changelogNext"
                                },
                                language,
                            ),
                            onClick = {
                                if (isLast) onAcknowledge() else onStepChanged(page.index + 1)
                            },
                            modifier = Modifier.weight(BookclubChangelogMetric.primaryWeight),
                            size = BookclubButtonSize.Large,
                            enabled = !isAcknowledging,
                            isLoading = isAcknowledging && isLast,
                            trailingIcon = if (isLast) Icons.Filled.Check else Icons.AutoMirrored.Filled.ArrowForward,
                        )
                    }
                }
            }
        }
    }
}

/**
 * One stage of the arrival. Each stage is a whole number of 80ms steps into the same 900ms
 * pass, so the card, the art, the three lines of copy and the footer read as one movement
 * rather than as six animations.
 */
private val changelogEntranceTimelineMillis =
    BookclubMotion.changelogEntranceMillis +
        BookclubMotion.changelogStaggerMillis * BookclubChangelogMetric.entranceFooterStep

/** The scrim leads: a plain 200ms colour fade on the standard curve, ahead of the card. */
private fun scrimProgress(progress: Float): Float {
    val elapsed = progress * changelogEntranceTimelineMillis
    return BookclubMotion.pressEasing.transform(
        (elapsed / BookclubMotion.baseMillis).coerceIn(0f, 1f)
    )
}

private fun stageProgress(progress: Float, step: Int): Float {
    val elapsed = progress * changelogEntranceTimelineMillis
    val local = (elapsed - BookclubMotion.changelogStaggerMillis * step) /
        BookclubMotion.changelogEntranceMillis
    return BookclubMotion.changelogEasing.transform(local.coerceIn(0f, 1f))
}

/** A line of copy joining the arrival: it lifts into place and fades up, nothing else. */
private fun Modifier.entranceRise(stage: Float): Modifier = graphicsLayer {
    alpha = stage
    translationY = BookclubChangelogMetric.entranceCopyRise.toPx() * (1f - stage)
}

/** The platform's disabled-animation setting removes the whole sequence, final state kept. */
@Composable
private fun shouldAnimateChangelogEntrance(): Boolean {
    val view = LocalView.current
    return remember(view) {
        Settings.Global.getFloat(
            view.context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) != 0f
    }
}

private val WhatIsNewStep.titleKey: String
    get() = when (this) {
        WhatIsNewStep.Intro -> "changelogIntroTitle"
        WhatIsNewStep.Notes -> "changelogNotesTitle"
        WhatIsNewStep.Join -> "changelogJoinTitle"
        WhatIsNewStep.Notifications -> "changelogNotificationsTitle"
        WhatIsNewStep.Rules -> "changelogRulesTitle"
    }

private val WhatIsNewStep.bodyKey: String
    get() = when (this) {
        WhatIsNewStep.Intro -> "changelogIntroBody"
        WhatIsNewStep.Notes -> "changelogNotesBody"
        WhatIsNewStep.Join -> "changelogJoinBody"
        WhatIsNewStep.Notifications -> "changelogNotificationsBody"
        WhatIsNewStep.Rules -> "changelogRulesBody"
    }

private fun artworkFor(step: WhatIsNewStep, language: ProductLanguage): Int = when (language) {
    ProductLanguage.EnglishUS -> when (step) {
        WhatIsNewStep.Intro -> R.drawable.bookclub_update_v1_step1_en_us
        WhatIsNewStep.Notes -> R.drawable.bookclub_update_v1_step2_en_us
        WhatIsNewStep.Join -> R.drawable.bookclub_update_v1_step3_en_us
        WhatIsNewStep.Notifications -> R.drawable.bookclub_update_v1_step4_en_us
        WhatIsNewStep.Rules -> R.drawable.bookclub_update_v1_step5_en_us
    }
    ProductLanguage.PortugueseBR -> when (step) {
        WhatIsNewStep.Intro -> R.drawable.bookclub_update_v1_step1_pt_br
        WhatIsNewStep.Notes -> R.drawable.bookclub_update_v1_step2_pt_br
        WhatIsNewStep.Join -> R.drawable.bookclub_update_v1_step3_pt_br
        WhatIsNewStep.Notifications -> R.drawable.bookclub_update_v1_step4_pt_br
        WhatIsNewStep.Rules -> R.drawable.bookclub_update_v1_step5_pt_br
    }
}
