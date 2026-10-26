package com.bookclub.app.feature.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.search.models.BookSearchItem
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubCommunityRating
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubIconButton
import com.bookclub.app.ui.components.BookclubRatingBadge
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** One search result card. [onOpen] opens the details page; [onAdd] adds the book to the library. */
@Composable
internal fun SearchResultRow(
    item: BookSearchItem,
    copy: ProductCopy,
    language: ProductLanguage,
    isAdded: Boolean,
    isAdding: Boolean,
    isAddDisabled: Boolean,
    onOpen: () -> Unit,
    onAdd: () -> Unit,
) {
    BookclubCard(contentPadding = BookclubSpace.cardPadding) {
        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.Top) {
            BookclubCover(
                item.title,
                item.coverURL?.toString(),
                width = BookclubCoverMetric.smallWidth,
                onClick = onOpen,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(
                        Modifier.weight(1f).bookclubPress(role = Role.Button) { onOpen() },
                        verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
                    ) {
                        Text(item.title, style = BookclubThemeValues.type.headlineSmall)
                        Text(
                            item.authorLine,
                            style = BookclubThemeValues.type.labelSmall,
                            color = BookclubThemeValues.colors.onSurfaceVariant,
                            maxLines = 2,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1), verticalAlignment = Alignment.CenterVertically) {
                            item.pageCount?.takeIf { it > 0 }?.let {
                                Text(
                                    copy.text("searchPageCount", language, parameters = mapOf("pages" to it.toString())),
                                    style = BookclubThemeValues.type.labelSmall,
                                    color = BookclubThemeValues.colors.onSurfaceVariant,
                                )
                            }
                            item.averageRating?.value?.let { BookclubRatingBadge(it) }
                        }
                    }
                    // The button is taller than one title line; pull it up so its centre sits on the title line.
                    val titleLine = with(LocalDensity.current) { BookclubThemeValues.type.headlineSmall.lineHeight.toDp() }
                    BookclubIconButton(
                        icon = Icons.Outlined.Info,
                        contentDescription = copy.text("searchDetailsAction", language),
                        onClick = onOpen,
                        modifier = Modifier.offset(y = (titleLine - BookclubSpace.minimumTouchTarget) / 2),
                        tint = BookclubThemeValues.colors.primary,
                    )
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Weighted without fill: the Add action is measured first so a wide rating or a large font scale can never squeeze it out.
                    item.communityRating?.let {
                        BookclubCommunityRating(it, copy, language, Modifier.weight(1f, fill = false))
                    } ?: Spacer(Modifier.weight(1f, fill = false))
                    Spacer(Modifier.width(BookclubSpace.s1))
                    SearchAddControl(item, isAdded, isAdding, isAddDisabled, copy, language, onAdd)
                }
            }
        }
    }
}

@Composable
private fun SearchAddControl(
    item: BookSearchItem,
    isAdded: Boolean,
    isAdding: Boolean,
    isAddDisabled: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onAdd: () -> Unit,
) {
    when {
        isAdded -> Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = BookclubThemeValues.colors.primary,
                modifier = Modifier.size(BookclubIconSize.extraSmall),
            )
            Spacer(Modifier.width(BookclubSpace.micro))
            Text(copy.text("searchAdded", language), style = BookclubThemeValues.type.labelBold, color = BookclubThemeValues.colors.primary)
        }
        isAdding -> CircularProgressIndicator(Modifier.size(BookclubIconSize.extraLarge), color = BookclubThemeValues.colors.primary)
        item.isAddable -> BookclubButton(
            label = copy.text("searchAddAction", language),
            onClick = onAdd,
            modifier = Modifier.testTag("search.add.${item.id}"),
            enabled = !isAddDisabled,
            variant = BookclubButtonVariant.Tonal,
            size = BookclubButtonSize.Small,
            fullWidth = false,
        )
        else -> Text(
            copy.text("searchNotAddable", language),
            style = BookclubThemeValues.type.labelSmall,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
    }
}
