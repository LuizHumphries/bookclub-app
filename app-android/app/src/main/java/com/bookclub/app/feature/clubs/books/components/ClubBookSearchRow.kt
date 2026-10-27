package com.bookclub.app.feature.clubs.books.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.search.models.BookSearchItem
import com.bookclub.app.ui.LocalProductCopy
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

@Composable
internal fun ClubBookSearchRow(item: BookSearchItem, copy: BookclubCopy, isAlreadyAdded: Boolean, isAdding: Boolean,
    isAddInFlight: Boolean, addActionLabel: String?, onAdd: () -> Unit, onDetails: () -> Unit) {
    val catalog = LocalProductCopy.current
    BookclubCard(contentPadding = BookclubSpace.cardPadding) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
            BookclubCover(item.title, item.coverURL?.toString(), width = BookclubCoverMetric.mediumWidth)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                Text(item.title, style = BookclubThemeValues.type.headlineSmall)
                Text(item.authorLine, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant, maxLines = 2)
                item.communityRating?.let { BookclubCommunityRating(it, catalog, copy.language, inline = true) }
                val gap = BookclubSpace.gutter
                val stackGap = BookclubSpace.s1
                Layout(modifier = Modifier.fillMaxWidth(), content = {
                    Row(Modifier.defaultMinSize(minWidth = BookclubSpace.tapTarget, minHeight = BookclubSpace.tapTarget)
                        .clickable(interactionSource = remember { MutableInteractionSource() },
                            indication = rememberBookclubPressIndication(RectangleShape, null, null), onClick = onDetails)
                        .testTag("club.book-picker.details.${item.id}"),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                        Text(copy.text("clubBookDetailsAction"), style = BookclubThemeValues.type.labelBold)
                        BookclubChevron(size = BookclubIconSize.small, tint = BookclubThemeValues.colors.onSurface)
                    }
                    when {
                        isAlreadyAdded -> Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CheckCircle, null, Modifier.size(BookclubIconSize.small), tint = BookclubThemeValues.colors.primary)
                            Text(copy.text("clubBookAlreadyAdded"), style = BookclubThemeValues.type.labelBold, color = BookclubThemeValues.colors.primary)
                        }
                        isAdding -> CircularProgressIndicator(Modifier.size(BookclubIconSize.medium), color = BookclubThemeValues.colors.primary)
                        item.isAddable -> BookclubButton(addActionLabel ?: copy.text("clubAddBookAction"), onAdd,
                            variant = BookclubButtonVariant.Tonal, size = BookclubButtonSize.Small, fullWidth = false, enabled = !isAddInFlight)
                        else -> Text(copy.text("clubBookNotAddable"), style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
                    }
                }) { nodes, constraints ->
                    val loose = constraints.copy(minWidth = 0, minHeight = 0)
                    val details = nodes[0].measure(loose)
                    val status = nodes[1].measure(loose)
                    val horizontal = details.width + status.width + gap.roundToPx() <= constraints.maxWidth
                    val height = if (horizontal) maxOf(details.height, status.height) else details.height + stackGap.roundToPx() + status.height
                    layout(constraints.maxWidth, height) {
                        if (horizontal) { details.placeRelative(0, (height - details.height) / 2); status.placeRelative(constraints.maxWidth - status.width, (height - status.height) / 2) }
                        else { details.placeRelative(constraints.maxWidth - details.width, 0); status.placeRelative(constraints.maxWidth - status.width, details.height + stackGap.roundToPx()) }
                    }
                }
            }
        }
    }
}
