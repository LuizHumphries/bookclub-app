package com.bookclub.app.feature.readinginsights.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.advancedStatsBooks
import com.bookclub.app.core.copy.advancedStatsPages
import com.bookclub.app.core.copy.retrospectivaShareBrand
import com.bookclub.app.core.copy.retrospectivaTotals
import com.bookclub.app.feature.readinginsights.models.RetrospectivaSnapshot
import com.bookclub.app.ui.theme.BookclubPerksMetric
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** The same fixed 320×400dp card is shown in the preview and rendered for the PNG share. */
@Composable
internal fun RetrospectivaShareCard(
    snapshot: RetrospectivaSnapshot,
    identity: String?,
    copy: BookclubCopy,
) {
    val includedIdentity = identity?.takeIf(String::isNotEmpty)
    val stackSpacing = if (includedIdentity == null) BookclubSpace.stackLg else BookclubSpace.stackSm
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, 1f)) {
        Surface(
            modifier = Modifier.width(BookclubPerksMetric.shareWidth).height(BookclubPerksMetric.shareHeight)
                .testTag("retrospectiva.share.preview"),
            color = BookclubThemeValues.colors.primaryFixed,
            contentColor = BookclubThemeValues.colors.onSurface,
        ) {
            Layout(
                modifier = Modifier.fillMaxSize().padding(BookclubSpace.s3),
                content = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(stackSpacing),
                    ) {
                        Text(snapshot.year.toString(), style = BookclubThemeValues.type.headlineLarge, color = BookclubThemeValues.colors.primary)
                        Text(copy.retrospectivaTotals, style = BookclubThemeValues.type.headlineMedium)
                        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                            InsightValue(
                                copy.advancedStatsBooks,
                                snapshot.totals.booksFinished.toString(),
                                BookclubThemeValues.type.headlineSmall,
                            )
                            InsightValue(
                                copy.advancedStatsPages,
                                snapshot.totals.pagesFinished.toString(),
                                BookclubThemeValues.type.headlineSmall,
                            )
                        }
                        snapshot.topGenres.firstOrNull()?.let {
                            Text(
                                it.name,
                                style = BookclubThemeValues.type.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(stackSpacing),
                    ) {
                        includedIdentity?.let {
                            Text(
                                it,
                                style = BookclubThemeValues.type.labelBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(copy.retrospectivaShareBrand, style = BookclubThemeValues.type.headlineSmall, color = BookclubThemeValues.colors.primary)
                    }
                },
            ) { measurables, constraints ->
                // SwiftUI applies card padding before its fixed outer frame. Its VStack keeps
                // natural child heights and can overflow the padded viewport when it is full.
                // Compose's bounded weighted Column clamps the spacer and can also compress gaps,
                // so measure both natural stacks at the exact inner width and place them in order.
                val childConstraints = Constraints(
                    minWidth = constraints.maxWidth,
                    maxWidth = constraints.maxWidth,
                    maxHeight = Constraints.Infinity,
                )
                val top = measurables[0].measure(childConstraints)
                val footer = measurables[1].measure(childConstraints)
                val gap = stackSpacing.roundToPx()
                val requiredHeight = top.height + footer.height + 2 * gap
                val spacerHeight = (constraints.maxHeight - requiredHeight).coerceAtLeast(0)
                layout(constraints.maxWidth, constraints.maxHeight) {
                    top.placeRelative(0, 0)
                    footer.placeRelative(0, top.height + gap + spacerHeight + gap)
                }
            }
        }
    }
}

