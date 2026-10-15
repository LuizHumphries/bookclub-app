package com.bookclub.app.feature.reactions.composer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.reactions.models.PageReactionComposerStep
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** Back, title, step counter and close; stacks the title below the controls for narrow widths or large fonts. */
@Composable
internal fun PageReactionComposerHeader(
    step: PageReactionComposerStep,
    isSaving: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onBack: () -> Unit,
    onClose: () -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = BookclubSpace.pageHorizontalInset)
            .padding(top = BookclubSpace.s1),
    ) {
        val stackHeader = maxWidth < BookclubSpace.s6 * 8 ||
            LocalDensity.current.fontScale > 1f
        if (stackHeader) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (step != PageReactionComposerStep.Audience) {
                        PageReactionComposerBackButton(
                            enabled = !isSaving,
                            copy = copy,
                            language = language,
                            onClick = onBack,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    PageReactionComposerStepCounter(step)
                    PageReactionComposerCloseButton(
                        enabled = !isSaving,
                        copy = copy,
                        language = language,
                        onClick = onClose,
                    )
                }
                Text(
                    copy.text("reactionsComposerTitle", language),
                    modifier = Modifier.fillMaxWidth(),
                    style = BookclubThemeValues.type.headlineMedium,
                    color = BookclubThemeValues.colors.onSurface,
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (step != PageReactionComposerStep.Audience) {
                    PageReactionComposerBackButton(
                        enabled = !isSaving,
                        copy = copy,
                        language = language,
                        onClick = onBack,
                    )
                }
                Text(
                    copy.text("reactionsComposerTitle", language),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = BookclubSpace.s1),
                    style = BookclubThemeValues.type.headlineMedium,
                    color = BookclubThemeValues.colors.onSurface,
                )
                PageReactionComposerStepCounter(step)
                PageReactionComposerCloseButton(
                    enabled = !isSaving,
                    copy = copy,
                    language = language,
                    onClick = onClose,
                )
            }
        }
    }
}
