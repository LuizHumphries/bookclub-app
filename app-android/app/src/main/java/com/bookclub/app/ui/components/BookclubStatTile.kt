package com.bookclub.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubStatCardMetric
import com.bookclub.app.ui.theme.BookclubThemeValues
import java.text.NumberFormat

/**
 * One number over its label (`components.statCard`). With [onClick] the tile is a single
 * button named "label, value" whose click label is [hint]; without one it is plain text.
 */
data class BookclubStatTileSpec(
    val value: Long,
    val label: String,
    val testTag: String,
    val ink: Color? = null,
    val hint: String? = null,
    val onClick: (() -> Unit)? = null,
)

@Composable
fun BookclubStatTile(spec: BookclubStatTileSpec, modifier: Modifier = Modifier) {
    val formatted = NumberFormat.getIntegerInstance().format(spec.value)
    val spoken = "${spec.label}, $formatted"
    val press = spec.onClick?.let { onClick ->
        Modifier.bookclubPress(onClickLabel = spec.hint, onClick = onClick)
    } ?: Modifier
    Column(
        modifier = modifier
            .testTag(spec.testTag)
            .then(press)
            .defaultMinSize(minHeight = BookclubStatCardMetric.minimumTarget)
            .clearAndSetSemantics { contentDescription = spoken },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(BookclubStatCardMetric.valueLabelGap, Alignment.CenterVertically),
    ) {
        Text(
            formatted,
            modifier = Modifier.fillMaxWidth(),
            style = BookclubThemeValues.type.headlineMedium,
            color = spec.ink ?: BookclubThemeValues.colors.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Clip,
        )
        Text(
            spec.label,
            modifier = Modifier.fillMaxWidth(),
            style = BookclubThemeValues.type.labelSmall,
            color = BookclubThemeValues.colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** Tiles in one row, reflowing to two columns at the accessibility font scale. */
@Composable
fun BookclubStatStrip(tiles: List<BookclubStatTileSpec>, modifier: Modifier = Modifier) {
    val reflow = LocalDensity.current.fontScale >= BookclubLayout.accessibilityStackFontScale
    if (reflow) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(BookclubStatCardMetric.reflowGap)) {
            tiles.chunked(2).forEach { pair ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(BookclubStatCardMetric.reflowGap),
                    verticalAlignment = Alignment.Top,
                ) {
                    pair.forEach { BookclubStatTile(it, Modifier.weight(1f)) }
                }
            }
        }
    } else {
        Row(
            modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(BookclubStatCardMetric.stripGap),
            verticalAlignment = Alignment.Top,
        ) {
            tiles.forEach { BookclubStatTile(it, Modifier.weight(1f)) }
        }
    }
}
