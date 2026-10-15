package com.bookclub.app.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/**
 * A settings row whose value is a choice rather than a fact, so the options sit under the title
 * instead of squeezing onto the trailing edge.
 */
@Composable
internal fun ChoiceRow(title: String, options: @Composable () -> Unit) {
    Column(
        modifier = Modifier.padding(
            horizontal = BookclubSpace.cardPadding,
            vertical = BookclubSpace.stackSm,
        ),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
    ) {
        Text(
            title,
            style = BookclubThemeValues.type.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = BookclubThemeValues.colors.onSurface,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            options()
        }
    }
}
