package com.bookclub.app.feature.reactions.composer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.reactions.PAGE_REACTION_CHARACTER_LIMIT
import com.bookclub.app.core.product.reactions.limitedPageReactionText
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** Step 3: text plus at most one emoji, with a visible character counter. */
@Composable
internal fun PageReactionComposerComposeStep(
    text: String,
    emoji: String?,
    characterCount: Int,
    enabled: Boolean,
    textFocusRequester: FocusRequester,
    copy: ProductCopy,
    language: ProductLanguage,
    onTextChange: (String) -> Unit,
    onOpenEmoji: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val atLimit = characterCount >= PAGE_REACTION_CHARACTER_LIMIT
    Text(copy.text("reactionsComposeStep", language), style = BookclubThemeValues.type.headlineSmall)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BookclubRadius.small),
        color = BookclubThemeValues.colors.surfaceContainerLowest,
        border = BorderStroke(BookclubRadius.hairline, BookclubThemeValues.colors.outlineVariant),
    ) {
        Column {
            BasicTextField(
                value = text,
                onValueChange = { onTextChange(limitedPageReactionText(it, emoji)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reaction.composer.text")
                    .focusRequester(textFocusRequester),
                textStyle = BookclubThemeValues.type.bodyLarge.copy(
                    color = BookclubThemeValues.colors.onSurface,
                ),
                enabled = enabled,
                minLines = 3,
                maxLines = 8,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = BookclubSpace.s2, vertical = BookclubSpace.s2),
                    ) {
                        if (text.isEmpty()) {
                            Text(
                                copy.text("reactionsComposePlaceholder", language),
                                style = BookclubThemeValues.type.bodyLarge,
                                color = BookclubThemeValues.colors.outline,
                            )
                        }
                        innerTextField()
                    }
                },
            )
            HorizontalDivider(color = BookclubThemeValues.colors.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = BookclubSpace.s1, vertical = BookclubSpace.micro),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
            ) {
                PageReactionComposerToolButtons(
                    copy = copy,
                    language = language,
                    emoji = emoji,
                    onOpenEmoji = onOpenEmoji,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "$characterCount/$PAGE_REACTION_CHARACTER_LIMIT",
                    modifier = Modifier
                        .semantics {
                            contentDescription = copy.text(
                                "reactionComposerCounter",
                                language,
                                parameters = mapOf("count" to characterCount.toString()),
                            )
                        }
                        .testTag("reaction.composer.counter"),
                    style = BookclubThemeValues.type.labelSmall,
                    color = if (atLimit) BookclubThemeValues.colors.error else BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
        }
    }
}
