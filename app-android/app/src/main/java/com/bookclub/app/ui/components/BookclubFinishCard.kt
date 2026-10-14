package com.bookclub.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
fun BookclubFinishCard(
    title: String,
    body: String,
    doneLabel: String,
    onDismiss: () -> Unit,
    stats: BookclubCompletionStats? = null,
    pagesLabel: String = "",
    daysLabel: String = "",
    streakLabel: String = "",
) {
    val colors = BookclubThemeValues.colors
    BookclubCard(contentPadding = BookclubSpace.cardPaddingLg) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        ) {
            Icon(
                Icons.Outlined.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(BookclubSpace.s5),
                tint = colors.tertiary,
            )
            Text(title, style = BookclubThemeValues.type.headlineMedium, color = colors.onSurface, textAlign = TextAlign.Center)
            Text(body, style = BookclubThemeValues.type.bodyMedium, color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
            stats?.let {
                BookclubCompletionStatsRow(
                    stats = it,
                    pagesLabel = pagesLabel,
                    daysLabel = daysLabel,
                    streakLabel = streakLabel,
                )
            }
            BookclubButton(
                label = doneLabel,
                onClick = onDismiss,
                modifier = Modifier.padding(top = BookclubSpace.s1),
                size = BookclubButtonSize.Medium,
            )
        }
    }
}
