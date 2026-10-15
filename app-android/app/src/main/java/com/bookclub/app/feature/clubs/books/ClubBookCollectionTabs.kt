package com.bookclub.app.feature.clubs.books

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.bookclubSelectable
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

internal enum class ClubBookCollectionTab {
    ToRead,
    PastRead,
}

@Composable
internal fun ClubBookCollectionTabs(
    selected: ClubBookCollectionTab,
    copy: ProductCopy,
    language: ProductLanguage,
    enabled: Boolean = true,
    onSelect: (ClubBookCollectionTab) -> Unit,
) {
    val colors = BookclubThemeValues.colors
    val shape = RoundedCornerShape(BookclubRadius.pill)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = colors.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(BookclubRadius.hairline),
        ) {
            ClubBookCollectionTabButton(
                label = copy.text("clubAddBookMode", language),
                selected = selected == ClubBookCollectionTab.ToRead,
                selectedFill = colors.primaryFixed,
                selectedInk = colors.onPrimaryFixedVariant,
                shape = shape,
                modifier = Modifier.weight(1f),
                enabled = enabled,
                onClick = { onSelect(ClubBookCollectionTab.ToRead) },
            )
            ClubBookCollectionTabButton(
                label = copy.text("clubPastReadsTitle", language),
                selected = selected == ClubBookCollectionTab.PastRead,
                selectedFill = colors.tertiary,
                selectedInk = colors.onTertiary,
                shape = shape,
                modifier = Modifier.weight(1f),
                enabled = enabled,
                onClick = { onSelect(ClubBookCollectionTab.PastRead) },
            )
        }
    }
}

@Composable
private fun ClubBookCollectionTabButton(
    label: String,
    selected: Boolean,
    selectedFill: androidx.compose.ui.graphics.Color,
    selectedInk: androidx.compose.ui.graphics.Color,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .heightIn(min = BookclubSpace.minimumTouchTarget)
            .alpha(if (enabled) BookclubLayout.fullAlpha else BookclubLayout.disabledAlpha)
            .background(if (selected) selectedFill else androidx.compose.ui.graphics.Color.Transparent, shape)
            .bookclubSelectable(
                selected = selected,
                enabled = enabled,
                role = Role.Tab,
                shape = shape,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = BookclubSpace.stackSm),
            style = BookclubThemeValues.type.labelBold,
            color = if (selected) selectedInk else BookclubThemeValues.colors.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
