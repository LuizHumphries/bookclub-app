package com.bookclub.app.feature.sharedreading

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubCompletionBurst
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun SharedReadingCompletionDialog(
    completion: SharedReadingCompletion,
    copy: ProductCopy,
    language: ProductLanguage,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Box(
            Modifier
                .widthIn(max = com.bookclub.app.ui.theme.BookclubCompletion.cardWidth)
                .padding(vertical = BookclubSpace.s6 * 2),
        ) {
            BookclubCard(contentPadding = BookclubSpace.cardPaddingLg) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
                ) {
                    Icon(
                        Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        tint = BookclubThemeValues.colors.tertiary,
                    )
                    Text(
                        copy.text("sharedReadingCompletionTitle", language),
                        style = BookclubThemeValues.type.headlineMedium,
                        color = BookclubThemeValues.colors.onSurface,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                    SharedReadingCompletionFact(
                        label = copy.text("clubNameLabel", language),
                        value = completion.clubName,
                    )
                    SharedReadingCompletionFact(
                        label = copy.text("sharedReadingBookSection", language),
                        value = completion.bookTitle,
                    )
                    Text(
                        copy.text(
                            "sharedReadingFinished",
                            language,
                            parameters = mapOf("date" to completion.finishedDate),
                        ),
                        style = BookclubThemeValues.type.labelSmall,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                    BookclubButton(
                        label = copy.text("sharedReadingCompletionDone", language),
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                        size = BookclubButtonSize.Medium,
                    )
                }
            }
            BookclubCompletionBurst(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(top = BookclubSpace.s2)
                    .height(BookclubSpace.s6),
            )
        }
    }
}
