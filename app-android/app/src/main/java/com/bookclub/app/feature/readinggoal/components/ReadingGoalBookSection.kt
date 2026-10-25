package com.bookclub.app.feature.readinggoal.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForwardIos
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.readingGoalShowMore
import com.bookclub.app.ui.LocalProductLanguage
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubSectionTitle
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

internal class ReadingGoalBookSection {
    data class Item(
        val id: String,
        val bookID: String,
        val title: String,
        val coverURL: String?,
    )
}

@Composable
internal fun ReadingGoalBookSection(
    title: String,
    emptyText: String,
    items: List<ReadingGoalBookSection.Item>,
    hasNextPage: Boolean,
    isLoadingMore: Boolean,
    copy: ProductCopy,
    identifier: String,
    onOpen: (String) -> Unit,
    onShowMore: () -> Unit,
) {
    val language = LocalProductLanguage.current
    Column(Modifier.testTag(identifier), verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        BookclubSectionTitle(title)
        if (items.isEmpty()) {
            Text(emptyText, style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
        } else {
            BookclubCard(contentPadding = BookclubSpace.zero, contentSpacing = BookclubSpace.zero) {
                items.forEachIndexed { index, item ->
                    Row(
                        modifier = Modifier.fillMaxWidth().bookclubPress(role = Role.Button, onClick = { onOpen(item.bookID) })
                            .padding(BookclubSpace.stackSm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                    ) {
                        BookclubCover(item.title, item.coverURL, width = BookclubCoverMetric.smallWidth)
                        Text(item.title, Modifier.weight(1f), style = BookclubThemeValues.type.labelBold, color = BookclubThemeValues.colors.onSurface)
                        Icon(Icons.AutoMirrored.Outlined.ArrowForwardIos, contentDescription = null, tint = BookclubThemeValues.colors.onSurfaceVariant)
                    }
                    if (index < items.lastIndex) HorizontalDivider(
                        modifier = Modifier.padding(start = BookclubSpace.cardPaddingLg),
                        color = BookclubThemeValues.colors.outlineVariant,
                    )
                }
            }
            if (hasNextPage) BookclubButton(
                label = copy.readingGoalShowMore(language),
                onClick = onShowMore,
                modifier = Modifier.testTag("$identifier.more"),
                variant = BookclubButtonVariant.Text,
                size = BookclubButtonSize.Medium,
                enabled = !isLoadingMore,
            )
        }
    }
}
