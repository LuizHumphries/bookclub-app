package com.bookclub.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import com.bookclub.app.ui.theme.BookclubReadingProgress
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
fun BookclubProgressDial(
    fraction: Float,
    text: String?,
    modifier: Modifier = Modifier,
    diameter: Dp = BookclubSpace.readingDialLarge,
) {
    val strokeWidth = diameter * 0.08f
    Box(modifier.size(diameter), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            progress = { fraction.coerceIn(0f, 1f) },
            modifier = Modifier.size(diameter),
            color = BookclubReadingProgress.color(fraction),
            trackColor = BookclubThemeValues.colors.tertiaryTint16,
            strokeWidth = strokeWidth,
        )
        if (text == null) {
            Icon(
                imageVector = Icons.Filled.Book,
                contentDescription = null,
                modifier = Modifier.size(diameter * 0.30f),
                tint = BookclubThemeValues.colors.tertiary,
            )
        } else {
            Text(
                text,
                style = if (diameter >= BookclubSpace.readingDialLarge) BookclubThemeValues.type.headlineSmall
                else BookclubThemeValues.type.labelBold,
                color = BookclubThemeValues.colors.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}
