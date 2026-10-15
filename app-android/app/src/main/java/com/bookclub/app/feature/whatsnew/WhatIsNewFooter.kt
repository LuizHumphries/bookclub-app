package com.bookclub.app.feature.whatsnew

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.theme.BookclubChangelogMetric
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/**
 * Progress bar and the two actions. Back/Dismiss and Next/Done are weighted rather than split
 * evenly. The owner decides what each action does; `stage` is the footer's entrance progress.
 */
@Composable
internal fun WhatIsNewFooter(
    page: WhatIsNewStep,
    copy: ProductCopy,
    language: ProductLanguage,
    isAcknowledging: Boolean,
    errorMessage: String?,
    stage: Float,
    onRetreat: () -> Unit,
    onAdvance: () -> Unit,
) {
    val colors = BookclubThemeValues.colors
    val isLast = page == whatIsNewSteps.last()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = stage
                translationY = BookclubChangelogMetric.entranceFooterRise.toPx() *
                    (1f - stage)
            }
            .padding(
                start = BookclubSpace.cardPaddingLg,
                end = BookclubSpace.cardPaddingLg,
                top = BookclubSpace.s1,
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
            whatIsNewSteps.forEach { item ->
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

        if (errorMessage != null) {
            Text(
                errorMessage,
                style = BookclubThemeValues.type.bodyMedium,
                color = colors.error,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(BookclubChangelogMetric.footerGap)) {
            BookclubButton(
                label = copy.text(
                    if (page == WhatIsNewStep.Intro) "changelogDismiss" else "changelogBack",
                    language,
                ),
                onClick = onRetreat,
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
                onClick = onAdvance,
                modifier = Modifier.weight(BookclubChangelogMetric.primaryWeight),
                size = BookclubButtonSize.Large,
                enabled = !isAcknowledging,
                isLoading = isAcknowledging && isLast,
                trailingIcon = if (isLast) Icons.Filled.Check else Icons.AutoMirrored.Filled.ArrowForward,
            )
        }
    }
}
