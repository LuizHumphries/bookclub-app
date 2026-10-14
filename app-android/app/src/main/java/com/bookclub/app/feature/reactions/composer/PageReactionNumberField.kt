package com.bookclub.app.feature.reactions.composer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import com.bookclub.app.ui.theme.BookclubAccent
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubShadows
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun PageReactionNumberField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    isError: Boolean,
    enabled: Boolean,
    accent: BookclubAccent,
    prominent: Boolean = false,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    val colors = BookclubThemeValues.colors
    val cardShape = RoundedCornerShape(BookclubRadius.card)
    val cardShadow = BookclubShadows.clubReactionCard()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                shadowElevation = cardShadow.elevation.toPx()
                ambientShadowColor = cardShadow.color
                spotShadowColor = cardShadow.color
                shape = cardShape
            }
            .clip(cardShape)
            .background(accent.fill)
            .padding(BookclubSpace.s2),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
        ) {
            Icon(
                Icons.AutoMirrored.Outlined.MenuBook,
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.small),
                tint = accent.ink,
            )
            Text(label, style = BookclubThemeValues.type.labelBold, color = accent.ink)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            textStyle = (if (prominent) BookclubThemeValues.type.displayLarge else BookclubThemeValues.type.headlineLarge)
                .copy(color = colors.onSurface),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (prominent) BookclubSpace.s6 * 2 else BookclubSpace.s6 + BookclubSpace.s2)
                .focusRequester(focusRequester)
                .onFocusChanged { isFocused = it.isFocused }
                .padding(horizontal = BookclubSpace.s3, vertical = BookclubSpace.s2)
                .testTag("reactions.page")
                .semantics { contentDescription = label },
        )
    }
}
