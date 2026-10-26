package com.bookclub.app.feature.sharedreading.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.sharedreading.models.SelectionGlyph
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun SharedReadingManagerSelectionCard(
    eligibleBookCount: Int,
    copy: BookclubCopy,
    isSubmitting: Boolean,
    onChooseManual: () -> Unit,
    onChooseRandom: () -> Unit,
    onStartPoll: () -> Unit,
) {
    SelectionSurface {
        Column(Modifier.padding(BookclubSpace.cardPaddingLg), verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                Text(copy.text("sharedReadingManagerPrompt"), style = BookclubThemeValues.type.headlineMedium)
                Text(copy.text("sharedReadingManagerBody"), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
            }
            if (eligibleBookCount == 0) {
                Text(copy.text("sharedReadingNoEligibleBooks"), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
            }
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                SharedReadingManagerAction(copy.text("sharedReadingChooseManual"), copy.text("sharedReadingManualHint"), SelectionGlyph.Book, BookclubThemeValues.accents.cobalt, eligibleBookCount > 0 && !isSubmitting, onChooseManual)
                SharedReadingManagerAction(copy.text("sharedReadingChooseRandom"), copy.text("sharedReadingRandomHint"), SelectionGlyph.Shuffle, BookclubThemeValues.accents.amber, eligibleBookCount > 0 && !isSubmitting, onChooseRandom)
                SharedReadingManagerAction(copy.text("sharedReadingStartPoll"), copy.text("sharedReadingPollHint"), SelectionGlyph.Ballot, BookclubThemeValues.accents.moss, eligibleBookCount >= 2 && !isSubmitting, onStartPoll)
            }
        }
    }
}
