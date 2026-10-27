package com.bookclub.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.Dialog
import com.bookclub.app.ui.theme.BookclubCompletion
import com.bookclub.app.ui.theme.BookclubSpace

@Composable
fun BookclubFinishCelebration(
    title: String,
    body: String,
    doneLabel: String,
    onDismiss: () -> Unit,
    stats: BookclubCompletionStats? = null,
    pagesLabel: String = "",
    daysLabel: String = "",
    streakLabel: String = "",
    modifier: Modifier = Modifier,
) {
    com.bookclub.app.ui.NativeSheetPresentationEffect()
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier.widthIn(max = BookclubCompletion.cardWidth)
                .padding(vertical = BookclubSpace.s6 * 2),
        ) {
            BookclubFinishCard(
                title = title,
                body = body,
                doneLabel = doneLabel,
                onDismiss = onDismiss,
                stats = stats,
                pagesLabel = pagesLabel,
                daysLabel = daysLabel,
                streakLabel = streakLabel,
            )
            BookclubCompletionBurst(
                Modifier.align(Alignment.TopCenter).fillMaxWidth()
                    .padding(top = BookclubSpace.s2).height(BookclubSpace.s6),
            )
        }
    }
}
