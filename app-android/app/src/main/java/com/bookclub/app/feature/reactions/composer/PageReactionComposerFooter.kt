package com.bookclub.app.feature.reactions.composer

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.reactions.models.PageReactionComposerStep
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun PageReactionComposerFooter(
    step: PageReactionComposerStep,
    enabled: Boolean,
    isSaving: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onClick: () -> Unit,
) {
    HorizontalDivider(color = BookclubThemeValues.colors.outlineVariant)
    BookclubButton(
        label = copy.text(
            if (step == PageReactionComposerStep.Review) "reactionsReviewPublish" else "reactionsContinue",
            language,
        ),
        onClick = onClick,
        modifier = Modifier.padding(
            horizontal = BookclubSpace.pageHorizontalInset,
            vertical = BookclubSpace.s1,
        ).testTag(if (step == PageReactionComposerStep.Review) "reactions.publish" else "reactions.continue"),
        variant = BookclubButtonVariant.Solid,
        size = BookclubButtonSize.Large,
        fullWidth = true,
        enabled = enabled,
        isLoading = isSaving,
    )
}
