package com.bookclub.app.feature.account.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** A choice sits below its title, rather than competing with a trailing fact. */
@Composable
internal fun ChoiceRow(title: String, note: String? = null, options: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(
            horizontal = BookclubSpace.cardPadding,
            vertical = BookclubSpace.stackSm,
        ),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.tightGap)) {
            Text(title, style = BookclubThemeValues.type.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = BookclubThemeValues.colors.onSurface)
            note?.let { Text(it, style = BookclubThemeValues.type.labelSmall,
                color = BookclubThemeValues.colors.onSurfaceVariant) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1), verticalAlignment = Alignment.Top) {
            options()
            Spacer(Modifier.weight(1f))
        }
    }
}
