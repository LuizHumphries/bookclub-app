package com.bookclub.app.feature.reactions.composer

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.bookclub.app.feature.reactions.models.PageReactionComposerStep
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun PageReactionComposerStepCounter(step: PageReactionComposerStep) {
    Text(
        "${step.ordinal + 1} / ${PageReactionComposerStep.entries.size}",
        style = BookclubThemeValues.type.labelSmall,
        color = BookclubThemeValues.colors.onSurfaceVariant,
    )
}
