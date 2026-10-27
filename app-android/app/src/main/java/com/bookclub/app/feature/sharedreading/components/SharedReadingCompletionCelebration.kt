package com.bookclub.app.feature.sharedreading.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.sharedreading.models.SharedReadingCompletion
import com.bookclub.app.ui.components.BookclubCompletionBurst
import com.bookclub.app.ui.theme.BookclubSpace

@Composable
internal fun SharedReadingCompletionCelebration(
    completion: SharedReadingCompletion,
    copy: BookclubCopy,
    onDismiss: () -> Unit,
) {
    com.bookclub.app.ui.NativeSheetPresentationEffect()
    Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
        Box(
            Modifier
                .widthIn(max = com.bookclub.app.ui.theme.BookclubCompletion.cardWidth)
                .padding(vertical = BookclubSpace.s6 * 2),
        ) {
            SharedReadingCompletionCard(completion, copy, onDismiss)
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
