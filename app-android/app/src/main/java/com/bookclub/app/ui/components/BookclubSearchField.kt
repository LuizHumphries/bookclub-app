package com.bookclub.app.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.input.ImeAction
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
fun BookclubSearchField(
    placeholder: String,
    value: String,
    onValueChange: (String) -> Unit,
    clearLabel: String,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text(placeholder) },
        leadingIcon = {
            Icon(
                Icons.Outlined.Search,
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.search),
            )
        },
        trailingIcon = if (value.isNotEmpty()) {
            {
                BookclubIconButton(
                    icon = Icons.Outlined.Clear,
                    contentDescription = clearLabel,
                    onClick = { onValueChange("") },
                    tint = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
        } else {
            null
        },
        singleLine = true,
        shape = RoundedCornerShape(BookclubRadius.input),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = BookclubThemeValues.colors.primary,
            unfocusedBorderColor = BookclubThemeValues.colors.outlineVariant,
            focusedContainerColor = BookclubThemeValues.colors.surfaceContainerLowest,
            unfocusedContainerColor = BookclubThemeValues.colors.surfaceContainerLowest,
        ),
    )
}
