package com.bookclub.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.bookclub.app.ui.theme.BookclubAppIconPickerMetric
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

data class BookclubAppIconPickerItem(
    val id: String,
    val label: String,
    @param:DrawableRes val previewResource: Int,
)

/** Single-choice artwork grid used by Account Preferences. */
@Composable
fun BookclubAppIconPicker(
    title: String,
    items: List<BookclubAppIconPickerItem>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val columnCount = if (
        LocalDensity.current.fontScale >= BookclubLayout.accessibilityStackFontScale
    ) {
        BookclubAppIconPickerMetric.accessibilityColumnCount
    } else {
        BookclubAppIconPickerMetric.standardColumnCount
    }
    val shape = RoundedCornerShape(BookclubAppIconPickerMetric.previewRadius)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = BookclubSpace.cardPadding,
                vertical = BookclubSpace.stackSm,
            ),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
    ) {
        Text(
            title,
            style = BookclubThemeValues.type.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = BookclubThemeValues.colors.onSurface,
        )

        Column(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(BookclubAppIconPickerMetric.gridGap),
        ) {
            items.chunked(columnCount).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(BookclubAppIconPickerMetric.gridGap),
                    verticalAlignment = Alignment.Top,
                ) {
                    rowItems.forEach { item ->
                        val selected = item.id == selectedId
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .bookclubSelectable(
                                    selected = selected,
                                    role = Role.RadioButton,
                                    shape = shape,
                                    onClick = { onSelect(item.id) },
                                )
                                .semantics(mergeDescendants = true) {},
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(
                                BookclubAppIconPickerMetric.itemGap
                            ),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .then(
                                        if (selected) {
                                            Modifier.background(
                                                BookclubThemeValues.colors.primaryFixed,
                                                shape,
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .padding(BookclubAppIconPickerMetric.selectionInset),
                            ) {
                                Image(
                                    painter = painterResource(item.previewResource),
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize().clip(shape),
                                    contentScale = ContentScale.Crop,
                                )
                                if (selected) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(BookclubSpace.micro)
                                            .background(
                                                BookclubThemeValues.colors.surfaceContainerLowest,
                                                CircleShape,
                                            )
                                            .padding(BookclubSpace.micro),
                                    ) {
                                        Icon(
                                            Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(BookclubIconSize.extraLarge),
                                            tint = BookclubThemeValues.colors.primary,
                                        )
                                    }
                                }
                            }

                            Text(
                                item.label,
                                style = BookclubThemeValues.type.labelSmall,
                                color = BookclubThemeValues.colors.onSurface,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }
}
