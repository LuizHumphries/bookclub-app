package com.bookclub.app.feature.sharedreading.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.sharedreading.models.SelectionGlyph
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun SharedReadingManagerSelectionCard(
    eligibleBookCount: Int,
    isMutating: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onChooseManual: () -> Unit,
    onChooseRandom: () -> Unit,
    onStartPoll: () -> Unit,
) {
    SelectionSurface {
        Column(Modifier.padding(BookclubSpace.cardPaddingLg), verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                Text(copy.text("sharedReadingManagerPrompt", language), style = BookclubThemeValues.type.headlineMedium)
                Text(copy.text("sharedReadingManagerBody", language), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
            }
            if (eligibleBookCount == 0) {
                Text(copy.text("sharedReadingNoEligibleBooks", language), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
            }
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                SharedReadingManagerAction(copy.text("sharedReadingChooseManual", language), copy.text("sharedReadingManualHint", language), SelectionGlyph.Book, BookclubThemeValues.accents.cobalt, eligibleBookCount > 0 && !isMutating, onChooseManual)
                SharedReadingManagerAction(copy.text("sharedReadingChooseRandom", language), copy.text("sharedReadingRandomHint", language), SelectionGlyph.Shuffle, BookclubThemeValues.accents.amber, eligibleBookCount > 0 && !isMutating, onChooseRandom)
                SharedReadingManagerAction(copy.text("sharedReadingStartPoll", language), copy.text("sharedReadingPollHint", language), SelectionGlyph.Ballot, BookclubThemeValues.accents.moss, eligibleBookCount >= 2 && !isMutating, onStartPoll)
            }
        }
    }
}
