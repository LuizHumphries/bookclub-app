package com.bookclub.app.feature.clubs.books

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.item
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubSnapshot
import com.bookclub.app.feature.search.models.BookSearchItem
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubCommunityRating
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ClubBookSearchRow(
    item: BookSearchItem,
    snapshot: ClubSnapshot?,
    canAdd: Boolean,
    addingPastRead: Boolean,
    state: BookclubUiState,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    clubId: String,
    onDetails: () -> Unit,
    onSelectPastRead: () -> Unit,
) {
    val existing = snapshot?.books?.any {
        it.book.source == item.source.rawValue &&
            (it.book.id == item.bookID ||
                (!item.externalId.isNullOrBlank() && item.externalId == it.book.externalId))
    } == true
    val adding = state.product.clubs.bookPickerAddingId == item.id
    BookclubCard(contentPadding = BookclubSpace.cardPadding) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
            BookclubCover(item.title, item.coverURL?.toString(), width = BookclubCoverMetric.mediumWidth)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                Text(item.title, style = BookclubThemeValues.type.headlineSmall)
                Text(
                    item.authorLine,
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                    maxLines = 2,
                )
                item.communityRating?.let { BookclubCommunityRating(it, copy, language, inline = true) }
                // Details on the left, status/Add on the right; FlowRow wraps Add under Details at large font scales.
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.Center,
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                Text(
                    copy.text("clubBookDetailsAction", language),
                    modifier = Modifier
                        .defaultMinSize(minWidth = BookclubSpace.minimumTouchTarget, minHeight = BookclubSpace.minimumTouchTarget)
                        .bookclubPress(role = Role.Button, onClick = onDetails)
                        .wrapContentHeight(Alignment.CenterVertically)
                        .testTag("club.book-picker.details.${item.id}"),
                    style = BookclubThemeValues.type.labelBold,
                    color = BookclubThemeValues.colors.onSurface,
                )
                when {
                    existing -> Row(
                        modifier = Modifier.padding(top = BookclubSpace.s1),
                        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(BookclubIconSize.small),
                            tint = BookclubThemeValues.colors.primary,
                        )
                        Text(
                            copy.text("clubBookAlreadyAdded", language),
                            style = BookclubThemeValues.type.labelBold,
                            color = BookclubThemeValues.colors.primary,
                        )
                    }
                    adding -> CircularProgressIndicator(
                        Modifier.padding(top = BookclubSpace.s1).size(BookclubIconSize.large),
                        color = BookclubThemeValues.colors.primary,
                    )
                    !item.isAddable -> Text(
                        copy.text("clubBookNotAddable", language),
                        modifier = Modifier.padding(top = BookclubSpace.s1),
                        style = BookclubThemeValues.type.labelSmall,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                    else -> BookclubButton(
                        copy.text(if (addingPastRead) "clubAddToClubAction" else "clubAddBookAction", language),
                        onClick = {
                            if (addingPastRead) onSelectPastRead() else actions.addClubBook(clubId, item.id)
                        },
                        modifier = Modifier.padding(top = BookclubSpace.s1),
                        variant = BookclubButtonVariant.Tonal,
                        size = BookclubButtonSize.Small,
                        fullWidth = false,
                        enabled = (addingPastRead || canAdd) &&
                            state.product.clubs.bookPickerAddingId == null,
                    )
                }
                }
            }
        }
    }
}
