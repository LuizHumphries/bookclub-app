package com.bookclub.app.feature.reactions.composer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image as ImageIcon
import androidx.compose.material.icons.outlined.Movie as MovieIcon
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.feature.reactions.models.PickedPageReactionMedia
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun PageReactionComposerComposeStep(
    text: String,
    altText: String,
    media: PickedPageReactionMedia?,
    isImportingMedia: Boolean,
    enabled: Boolean,
    textFocusRequester: FocusRequester,
    copy: ProductCopy,
    language: ProductLanguage,
    onTextChange: (String) -> Unit,
    onAltTextChange: (String) -> Unit,
    showMediaPickers: Boolean,
    onPickImage: () -> Unit,
    onPickGif: () -> Unit,
    onRemoveMedia: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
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
                onValueChange = { onTextChange(it.takeCodePoints(200)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reactions.compose.text")
                    .focusRequester(textFocusRequester),
                textStyle = BookclubThemeValues.type.bodyLarge.copy(
                    color = BookclubThemeValues.colors.onSurface,
                ),
                enabled = enabled && !isImportingMedia,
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
                                if (media != null) copy.text("reactionsMediaCaption", language)
                                else copy.text("reactionsComposePlaceholder", language),
                                style = BookclubThemeValues.type.bodyLarge,
                                color = BookclubThemeValues.colors.outline,
                            )
                        }
                        innerTextField()
                    }
                },
            )
            if (showMediaPickers) HorizontalDivider(color = BookclubThemeValues.colors.outlineVariant)
            if (showMediaPickers) Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = BookclubSpace.s1, vertical = BookclubSpace.micro),
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
            ) {
                PageReactionComposerMediaPill(
                    label = copy.text("reactionsAddImage", language),
                    icon = Icons.Outlined.ImageIcon,
                    accent = BookclubThemeValues.accents.lagoon,
                    enabled = enabled && !isImportingMedia,
                    onClick = onPickImage,
                )
                PageReactionComposerMediaPill(
                    label = copy.text("reactionsAddGIF", language),
                    icon = Icons.Outlined.MovieIcon,
                    accent = BookclubThemeValues.accents.sunset,
                    enabled = enabled && !isImportingMedia,
                    onClick = onPickGif,
                )
            }
        }
    }
    if (isImportingMedia) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        ) {
            CircularProgressIndicator(modifier = Modifier.size(BookclubIconSize.medium))
            Text(copy.text("reactionsMediaLoading", language), style = BookclubThemeValues.type.bodyMedium)
        }
    }
    media?.let { selectedMedia ->
        PageReactionPickedMediaPreview(
            media = selectedMedia,
            altText = altText,
            copy = copy,
            language = language,
            onRemove = onRemoveMedia,
        )
        OutlinedTextField(
            value = altText,
            onValueChange = { onAltTextChange(it.takeCodePoints(300)) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(copy.text("reactionsMediaAltText", language)) },
            enabled = enabled && !isImportingMedia,
            singleLine = true,
            isError = altText.isNotBlank() && altText.trim().codePointCount(0, altText.trim().length) > 300,
        )
    }
}
