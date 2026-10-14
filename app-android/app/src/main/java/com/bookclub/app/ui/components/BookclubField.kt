package com.bookclub.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
fun BookclubField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    errorMessage: String? = null,
    secure: Boolean = false,
    revealed: Boolean = false,
    onToggleVisibility: (() -> Unit)? = null,
    revealLabel: String = "",
    hideLabel: String = "",
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    minLines: Int = 1,
    maxLines: Int = 1,
    onTrailingAction: (() -> Unit)? = null,
    trailingActionLabel: String = "",
    trailingActionIcon: ImageVector = Icons.Outlined.ArrowUpward,
    trailingActionEnabled: Boolean = true,
) {
    val colors = BookclubThemeValues.colors
    val resolvedMinLines = minLines.coerceIn(1, 6)
    val resolvedMaxLines = maxLines.coerceIn(resolvedMinLines, 6)
    val isSingleLine = resolvedMinLines == 1 && resolvedMaxLines == 1
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
    ) {
        Text(
            text = label,
            style = BookclubThemeValues.type.labelBold,
            color = colors.onSurfaceVariant,
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = BookclubSpace.controlHeight)
                .semantics { contentDescription = label },
            placeholder = if (placeholder.isEmpty()) null else {
                { Text(placeholder, style = BookclubThemeValues.type.bodyMedium) }
            },
            textStyle = BookclubThemeValues.type.bodyMedium,
            enabled = enabled,
            isError = errorMessage != null,
            singleLine = isSingleLine,
            minLines = resolvedMinLines,
            maxLines = resolvedMaxLines,
            shape = RoundedCornerShape(BookclubRadius.input),
            visualTransformation = if (secure && !revealed) {
                PasswordVisualTransformation()
            } else {
                VisualTransformation.None
            },
            trailingIcon = if ((secure && onToggleVisibility != null) || onTrailingAction != null) {
                {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (secure && onToggleVisibility != null) {
                            BookclubIconButton(
                                icon = if (revealed) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (revealed) hideLabel else revealLabel,
                                onClick = onToggleVisibility,
                                enabled = enabled,
                                tint = colors.onSurfaceVariant,
                            )
                        }
                        onTrailingAction?.let { action ->
                            BookclubIconButton(
                                icon = trailingActionIcon,
                                contentDescription = trailingActionLabel,
                                onClick = action,
                                enabled = enabled && trailingActionEnabled,
                                tint = colors.primary,
                            )
                        }
                    }
                }
            } else {
                null
            },
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.primary,
                unfocusedBorderColor = colors.outlineVariant,
                errorBorderColor = colors.error,
                focusedPlaceholderColor = colors.onSurfaceVariant,
                unfocusedPlaceholderColor = colors.onSurfaceVariant,
                errorPlaceholderColor = colors.onSurfaceVariant,
                focusedContainerColor = colors.surfaceContainerLowest,
                unfocusedContainerColor = colors.surfaceContainerLowest,
                errorContainerColor = colors.surfaceContainerLowest,
                disabledContainerColor = colors.surfaceContainerLow,
            ),
        )
        if (errorMessage != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    modifier = Modifier.size(BookclubIconSize.extraSmall),
                    tint = colors.error,
                )
                Text(
                    text = errorMessage,
                    style = BookclubThemeValues.type.labelSmall,
                    color = colors.error,
                )
            }
        }
    }
}
