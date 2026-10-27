package com.bookclub.app.feature.library.components

import com.bookclub.app.feature.library.models.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.library.models.LibraryQuery
import com.bookclub.app.feature.library.models.LibraryPlannedYearFilter
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

internal enum class LibraryQueryMenu {
    Sort,
    Filter,
}

internal enum class LibraryFilterMenuPage {
    Root,
    Genre,
    Date,
    PlannedYear,
}

/**
 * iOS keeps one reset on the first level of its nested filter menu. Android keeps the same
 * first-level reset in the Filter control and closes the complete drill-in menu after applying it.
 */

@Composable
internal fun LibraryClearFiltersItem(
    query: LibraryQuery,
    onQueryChange: (LibraryQuery) -> Unit,
    copy: ProductCopy,
    language: ProductLanguage,
    onDismissMenu: () -> Unit,
) {
    if (!query.hasContentFilters) return
    HorizontalDivider(color = BookclubThemeValues.colors.outlineVariant)
    DropdownMenuItem(
        text = { Text(copy.text("libraryQueryClearFilters", language)) },
        leadingIcon = {
            Icon(
                imageVector = Icons.Outlined.Replay,
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.medium),
            )
        },
        onClick = {
            onQueryChange(query.withoutContentFilters)
            onDismissMenu()
        },
    )
}

@Composable
internal fun LibraryQueryOptionItem(
    title: String,
    selected: Boolean,
    selectedLabel: String,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = { Text(title) },
        leadingIcon = if (selected) {
            {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(BookclubIconSize.medium),
                )
            }
        } else {
            null
        },
        modifier = Modifier.semantics {
            if (selected) stateDescription = selectedLabel
        },
        onClick = onClick,
    )
}

@Composable
internal fun LibraryFilterGroupItem(
    title: String,
    value: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                Text(title, style = BookclubThemeValues.type.labelBold)
                Text(
                    value,
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.medium),
            )
        },
        trailingIcon = {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.medium),
            )
        },
        onClick = onClick,
    )
}

@Composable
internal fun LibraryFilterMenuHeader(title: String, onBack: () -> Unit) {
    DropdownMenuItem(
        text = { Text(title, style = BookclubThemeValues.type.labelBold) },
        leadingIcon = {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.medium),
            )
        },
        onClick = onBack,
    )
    HorizontalDivider(color = BookclubThemeValues.colors.outlineVariant)
}

@Composable
internal fun LibraryUtilityControl(
    title: String,
    value: String,
    leadingIcon: ImageVector,
    isActive: Boolean,
    accessibilityTitle: String = title,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(BookclubRadius.small)
    Box(
        modifier = modifier
            .heightIn(min = BookclubSpace.minimumTouchTarget)
            .bookclubPress(
                onClickLabel = title,
                role = Role.Button,
                shape = shape,
                onClick = onClick,
            )
            .semantics {
                contentDescription = accessibilityTitle
                stateDescription = value
            },
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().heightIn(min = BookclubSpace.minimumTouchTarget),
            shape = shape,
            color = if (isActive) {
                BookclubThemeValues.colors.surfaceContainerHigh
            } else {
                BookclubThemeValues.colors.surfaceContainerLow
            },
            border = BorderStroke(BookclubRadius.hairline, BookclubThemeValues.colors.outlineVariant),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(
                    horizontal = BookclubSpace.s2,
                    vertical = BookclubSpace.s1,
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
            ) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(BookclubIconSize.medium),
                    tint = BookclubThemeValues.colors.onSurfaceVariant,
                )
                Text(
                    title,
                    modifier = Modifier.weight(1f),
                    style = BookclubThemeValues.type.labelBold,
                    color = BookclubThemeValues.colors.onSurface,
                )
                Icon(
                    imageVector = Icons.Outlined.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier.size(BookclubIconSize.small),
                    tint = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
        }
    }
}
