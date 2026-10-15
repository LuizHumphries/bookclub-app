package com.bookclub.app.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineBreak
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubThemeValues

/**
 * Identity names keep their product role at regular sizes and converge on the shared headline
 * role at Android accessibility font scales. The text is deliberately unconstrained vertically:
 * names are content, never a slot to ellipsize.
 */
@Composable
fun BookclubIdentityName(
    name: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    color: Color = BookclubThemeValues.colors.onSurface,
    standardStyle: TextStyle = BookclubThemeValues.type.displayLarge,
) {
    val style = if (LocalDensity.current.fontScale >= BookclubLayout.accessibilityStackFontScale) {
        BookclubThemeValues.type.headlineLarge
    } else {
        standardStyle
    }
    Text(
        text = name,
        modifier = modifier,
        style = style.copy(lineBreak = LineBreak.Heading),
        color = color,
    )
}
