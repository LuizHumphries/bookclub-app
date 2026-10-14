package com.bookclub.app.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
fun BookclubInlineLink(
    label: String,
    modifier: Modifier = Modifier,
    textAlign: TextAlign? = null,
    onClick: () -> Unit,
) {
    Text(
        text = label,
        modifier = modifier
            .bookclubPress(
                role = Role.Button,
                shape = RoundedCornerShape(BookclubRadius.pill),
                onClick = onClick,
            )
            .padding(vertical = BookclubSpace.stackSm),
        color = BookclubThemeValues.colors.primary,
        style = BookclubThemeValues.type.labelBold,
        textAlign = textAlign,
    )
}
