package com.bookclub.app.feature.whatsnew

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.theme.BookclubChangelogMetric
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/**
 * One tour page: the artwork and the scrolling copy. `stage` maps an entrance step to its
 * progress; Android keeps the error line in the copy column where iOS puts it in the footer.
 */
@Composable
internal fun WhatIsNewPage(
    step: WhatIsNewStep,
    copy: ProductCopy,
    language: ProductLanguage,
    errorMessage: String?,
    stage: (Int) -> Float,
    modifier: Modifier = Modifier,
) {
    val colors = BookclubThemeValues.colors
    Column(modifier = modifier.fillMaxWidth()) {
        // Transparent page art painted straight onto the card: it bleeds through the top
        // corners and dissolves in alpha at its lower edge, so the two fuse.
        val artStage = stage(BookclubChangelogMetric.entranceArtStep)
        Image(
            painter = painterResource(artworkFor(step, language)),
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
                        "step" to (step.index + 1).toString(),
                        "total" to whatIsNewSteps.size.toString(),
                    ),
                ),
                style = BookclubThemeValues.type.labelBold.copy(letterSpacing = 1.4.sp),
                color = colors.primary,
                modifier = Modifier.entranceRise(stage(BookclubChangelogMetric.entranceCopyStep)),
            )
            Text(
                copy.text(step.titleKey, language),
                style = BookclubThemeValues.type.headlineMedium,
                color = colors.onSurface,
                modifier = Modifier.entranceRise(stage(BookclubChangelogMetric.entranceCopyStep + 1)),
            )
            Text(
                copy.text(step.bodyKey, language),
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
    }
}
