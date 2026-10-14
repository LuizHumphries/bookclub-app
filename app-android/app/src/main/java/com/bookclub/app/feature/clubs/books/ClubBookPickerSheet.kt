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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.bookclub.app.core.product.ClubSnapshot
import com.bookclub.app.core.product.SearchBook
import com.bookclub.app.feature.clubs.overview.CancelSheet
import com.bookclub.app.feature.clubs.overview.ClubBookLimitExplanation
import com.bookclub.app.feature.clubs.overview.ClubSheetColumn
import com.bookclub.app.ui.BookclubActions
import com.bookclub.app.ui.clubCapabilities
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubCommunityRating
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubSearchField
import com.bookclub.app.ui.components.BookclubSearchLoadingRows
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubBookPickerSheet(
    clubId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[clubId]
    val canAdd = snapshot?.let(::clubCapabilities)?.canAddBook == true
    val canAddPastRead = snapshot?.let(::clubCapabilities)?.canAddPastRead == true
    val isFull = snapshot?.bookPolicy?.isAtCapacity == true
    // Every Add Book entry point starts in Para ler; capacity does not apply to Lidos.
    var addingPastRead by remember(clubId) { mutableStateOf(false) }
    // Past reads pick the book first; the member/date setup opens only after a selection.
    var setupItem by remember(clubId) { mutableStateOf<SearchBook?>(null) }
    val clubs = state.product.clubs
    // Hoisted above the details early return so closing details lands on the same result.
    val pickerScroll = rememberScrollState()
    var detailItem by remember(clubId) { mutableStateOf<SearchBook?>(null) }
    detailItem?.let { picked ->
        ClubBookDetailsPane(picked, state, copy, actions) { detailItem = null }
        return
    }
    setupItem?.let { picked ->
        ClubPastReadSetupPane(clubId, picked, snapshot, state, copy, actions) { setupItem = null }
        return
    }
    ClubSheetColumn(scrollState = pickerScroll) {
        Text(
            copy.text(if (addingPastRead) "clubAddPastReadTitle" else "clubAddBookTitle", language),
            style = BookclubThemeValues.type.headlineMedium,
        )
        if (canAddPastRead) {
            ClubBookCollectionTabs(
                selected = if (addingPastRead) {
                    ClubBookCollectionTab.PastRead
                } else {
                    ClubBookCollectionTab.ToRead
                },
                copy = copy,
                language = language,
                enabled = clubs.bookPickerAddingId == null,
                onSelect = { addingPastRead = it == ClubBookCollectionTab.PastRead },
            )
        }
        // Capacity applies only to future books. Lidos stays available without the promo.
        if (isFull && !addingPastRead) {
            ClubBookLimitExplanation(language, copy)
        }
        if (!addingPastRead && isFull) {
            BookclubNotice(
                clubs.bookPickerError ?: copy.text("clubBookFull", language),
                true,
            )
        } else if (addingPastRead || canAdd) {
            BookclubSearchField(
                placeholder = copy.text(if (addingPastRead) "clubAddPastReadTitle" else "clubBookSearchPlaceholder", language),
                value = clubs.bookPickerTerm,
                onValueChange = actions.updateClubBookSearchTerm,
                clearLabel = copy.text("searchClear", language),
                onSubmit = actions.submitClubBookSearch,
            )
            clubs.bookPickerError?.let { BookclubNotice(it, true) }
            when {
                clubs.bookPickerError != null && clubs.bookPickerResults.isEmpty() && !clubs.bookPickerIsSearching -> Unit
                clubs.bookPickerIsSearching && clubs.bookPickerResults.isEmpty() -> BookclubSearchLoadingRows(copy.text("clubLoading", language), showsDetails = false)
                clubs.bookPickerResults.isEmpty() && !clubs.bookPickerHasSearched -> BookclubEmptyState(
                    // intentionally no CTA: the search field above is the resolving action.
                    title = copy.text("clubBooksTitle", language),
                    body = copy.text("clubBookSearchEmpty", language),
                    icon = Icons.Outlined.AutoStories,
                    accent = BookclubThemeValues.accents.amber,
                )
                clubs.bookPickerResults.isEmpty() -> Text(
                    copy.text("clubBookSearchNoResults", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
                else -> Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
                    clubs.bookPickerResults.forEach { item ->
                        ClubBookSearchRow(
                            item,
                            snapshot,
                            true,
                            addingPastRead,
                            state,
                            copy,
                            language,
                            actions,
                            clubId,
                            onDetails = { detailItem = item },
                            onSelectPastRead = { setupItem = item },
                        )
                    }
                }
            }
        } else {
            BookclubNotice(copy.text("clubClosedNotice", language), false)
        }
        CancelSheet(language, copy, actions)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClubBookSearchRow(
    item: SearchBook,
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
        it.book.source == item.source &&
            (it.book.id == item.bookId ||
                (!item.externalId.isNullOrBlank() && item.externalId == it.book.externalId))
    } == true
    val adding = state.product.clubs.bookPickerAddingId == item.id
    BookclubCard(contentPadding = BookclubSpace.cardPadding) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
            BookclubCover(item.title, item.normalizedCoverUrl, width = BookclubCoverMetric.mediumWidth)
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
                        Modifier.padding(top = BookclubSpace.s1).size(BookclubIconSize.extraLarge),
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
