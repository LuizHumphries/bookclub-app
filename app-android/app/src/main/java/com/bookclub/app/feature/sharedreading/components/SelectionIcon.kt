package com.bookclub.app.feature.sharedreading.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.bookclub.app.feature.sharedreading.models.SelectionGlyph
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubSelection

/** Light vectors share the same 24-unit drawing grid as the native outline glyphs. */
@Composable
internal fun SelectionIcon(glyph: SelectionGlyph, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(BookclubIconSize.extraLarge)) {
        val unit = size.width / BookclubSelection.glyphGrid
        val stroke = BookclubSelection.glyphStroke.toPx() / unit
        withTransform({ scale(unit, unit, Offset.Zero) }) {
            fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
                drawLine(color, Offset(x1, y1), Offset(x2, y2), stroke, StrokeCap.Round)
            when (glyph) {
                SelectionGlyph.Book -> {
                    drawRoundRect(color, Offset(5f, 3f), Size(14f, 18f), CornerRadius(2f), style = Stroke(stroke))
                    line(8f, 3f, 8f, 21f)
                    line(12f, 7f, 16f, 7f)
                }
                SelectionGlyph.Shuffle -> {
                    val paths = listOf(
                        Path().apply { moveTo(3f, 6f); lineTo(6f, 6f); cubicTo(11f, 6f, 13f, 18f, 18f, 18f); lineTo(21f, 18f) },
                        Path().apply { moveTo(3f, 18f); lineTo(6f, 18f); cubicTo(11f, 18f, 13f, 6f, 18f, 6f); lineTo(21f, 6f) },
                    )
                    paths.forEach { drawPath(it, color, style = Stroke(stroke, cap = StrokeCap.Round)) }
                    line(18f, 3f, 21f, 6f); line(21f, 6f, 18f, 9f)
                    line(18f, 15f, 21f, 18f); line(21f, 18f, 18f, 21f)
                }
                SelectionGlyph.Ballot -> {
                    drawRoundRect(color, Offset(4f, 10f), Size(16f, 11f), CornerRadius(2f), style = Stroke(stroke))
                    drawRoundRect(color, Offset(9f, 3f), Size(6f, 10f), CornerRadius(1f), style = Stroke(stroke))
                    line(7f, 14f, 17f, 14f)
                }
                SelectionGlyph.Arrow -> {
                    line(6f, 18f, 18f, 6f); line(8f, 6f, 18f, 6f); line(18f, 6f, 18f, 16f)
                }
                SelectionGlyph.Close -> { line(6f, 6f, 18f, 18f); line(18f, 6f, 6f, 18f) }
                SelectionGlyph.Back -> { line(15f, 5f, 8f, 12f); line(8f, 12f, 15f, 19f) }
                SelectionGlyph.Radio -> drawCircle(color, 9f, Offset(12f, 12f), style = Stroke(stroke))
                SelectionGlyph.Check -> {
                    drawCircle(color, 9f, Offset(12f, 12f), style = Stroke(stroke))
                    line(8f, 12f, 11f, 15f); line(11f, 15f, 16f, 9f)
                }
                SelectionGlyph.Minus -> line(6f, 12f, 18f, 12f)
                SelectionGlyph.Plus -> { line(6f, 12f, 18f, 12f); line(12f, 6f, 12f, 18f) }
            }
        }
    }
}
