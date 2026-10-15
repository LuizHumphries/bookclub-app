package com.bookclub.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
fun BookclubSettingsRow(
    title: String,
    modifier: Modifier = Modifier,
    note: String? = null,
    value: String? = null,
    singleLineValue: Boolean = false,
    actionTone: Boolean = false,
    destructive: Boolean = false,
    showsChevron: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val clickable = if (onClick != null && enabled) {
        Modifier.bookclubPress(role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }
    val stackValue = value != null &&
        LocalDensity.current.fontScale >= BookclubLayout.accessibilityStackFontScale
    @Composable
    fun TitleContent(modifier: Modifier) {
        Column(
            modifier = modifier.then(
                if (note == null) Modifier else Modifier.padding(vertical = BookclubSpace.stackSm),
            ),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
        ) {
            Text(
                title,
                style = BookclubThemeValues.type.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = when {
                    destructive -> BookclubThemeValues.colors.error
                    actionTone -> BookclubThemeValues.colors.primary
                    enabled -> BookclubThemeValues.colors.onSurface
                    else -> BookclubThemeValues.colors.onSurfaceVariant
                },
            )
            note?.let {
                Text(
                    it,
                    style = BookclubThemeValues.type.labelSmall,
                    color = if (destructive) BookclubThemeValues.colors.error else BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
        }
    }

    @Composable
    fun Chevron() {
        if (showsChevron && onClick != null) {
            BookclubChevron(size = BookclubIconSize.small, tint = BookclubThemeValues.colors.outline)
        }
    }

    if (stackValue) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .then(clickable)
                .heightIn(min = BookclubSpace.minimumTouchTarget)
                .padding(horizontal = BookclubSpace.cardPadding, vertical = BookclubSpace.stackSm),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.labelControl),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TitleContent(Modifier.weight(1f))
                trailing?.invoke()
                Chevron()
            }
            Text(
                text = value.orEmpty(),
                modifier = Modifier.fillMaxWidth(),
                style = BookclubThemeValues.type.bodyMedium.copy(lineBreak = LineBreak.Paragraph),
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        }
    } else {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .then(clickable)
                .heightIn(min = BookclubSpace.minimumTouchTarget)
                .padding(horizontal = BookclubSpace.cardPadding),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (value != null && singleLineValue) {
                // The label takes what it needs and the value gets the rest on one
                // line; an address that still does not fit dissolves at its end.
                TitleContent(Modifier)
                var overflows by remember(value) { mutableStateOf(false) }
                Text(
                    text = value,
                    modifier = Modifier.weight(1f).then(
                        if (overflows) Modifier.bookclubTrailingFade(BookclubSpace.s3) else Modifier,
                    ),
                    onTextLayout = { result -> overflows = result.hasVisualOverflow },
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                )
            } else {
                TitleContent(Modifier.weight(1f))
                value?.let {
                    Text(
                        text = it,
                        // Account facts need more room than their short labels. The
                        // 1:2 relationship is the standard row contract; accessibility
                        // sizes move the value below instead of compressing either side.
                        modifier = Modifier.weight(2f),
                        style = BookclubThemeValues.type.bodyMedium.copy(lineBreak = LineBreak.Paragraph),
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                        textAlign = TextAlign.End,
                    )
                }
            }
            trailing?.invoke()
            Chevron()
        }
    }
}
