package com.bookclub.app.feature.sharedreading.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubBook
import com.bookclub.app.core.product.sharedreading.SharedReadingPoll
import com.bookclub.app.feature.sharedreading.models.SelectionGlyph
import com.bookclub.app.feature.sharedreading.models.sharedReadingVoteCount
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubCoverPlaceholder
import com.bookclub.app.ui.components.BookclubDropdownMenuItem
import com.bookclub.app.ui.components.BookclubIconButton
import com.bookclub.app.ui.components.bookclubSelectable
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun SharedReadingPollCard(
    poll: SharedReadingPoll,
    books: List<ClubBook>,
    canManage: Boolean,
    canVote: Boolean,
    isMutating: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onChooseManual: () -> Unit,
    onVote: (String) -> Unit,
    onCancel: () -> Unit,
) {
    val booksById = books.associateBy(ClubBook::id)
    var menuOpen by remember(poll.id) { mutableStateOf(false) }
    BookclubCard(contentPadding = BookclubSpace.cardPaddingLg) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
            ) {
                Text(copy.text("sharedReadingPollTitle", language), style = BookclubThemeValues.type.headlineSmall)
                Text(
                    copy.text("sharedReadingPollBody", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
            Text(
                sharedReadingVoteCount(copy, language, poll.totalVotes),
                style = BookclubThemeValues.type.labelSmall,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
            if (canManage) {
                Box {
                    BookclubIconButton(icon = Icons.Outlined.MoreHoriz, contentDescription = copy.text("clubMoreActions", language), enabled = !isMutating, onClick = { menuOpen = true })
                    DropdownMenu(menuOpen, onDismissRequest = { menuOpen = false }) {
                        BookclubDropdownMenuItem(label = copy.text("sharedReadingChooseManual", language), onClick = { menuOpen = false; onChooseManual() })
                        BookclubDropdownMenuItem(label = copy.text("sharedReadingCancelPoll", language), destructive = true, onClick = { menuOpen = false; onCancel() })
                    }
                }
            }
        }

        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            poll.options.forEach { option ->
                val book = booksById[option.clubBookId]
                val isSelected = poll.viewerVoteClubBookId == option.clubBookId
                val foreground = if (isSelected) {
                    BookclubThemeValues.colors.onPrimaryFixedVariant
                } else {
                    BookclubThemeValues.colors.onSurface
                }
                val optionShape = RoundedCornerShape(BookclubRadius.input)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { selected = isSelected }
                        .bookclubSelectable(
                            selected = isSelected,
                            role = Role.RadioButton,
                            enabled = canVote && !isMutating && !isSelected,
                            shape = optionShape,
                            onClick = { onVote(option.clubBookId) },
                        ),
                    shape = optionShape,
                    color = if (isSelected) {
                        BookclubThemeValues.colors.primaryFixed
                    } else {
                        BookclubThemeValues.colors.surfaceContainerLow
                    },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = BookclubSpace.minimumTouchTarget)
                            .padding(BookclubSpace.stackSm),
                        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (book == null) {
                            BookclubCoverPlaceholder(width = BookclubCoverMetric.smallWidth)
                        } else {
                            BookclubCover(
                                book.book.title,
                                book.book.normalizedCoverUrl,
                                width = BookclubCoverMetric.smallWidth,
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                        ) {
                            Text(
                                book?.book?.title ?: copy.text("sharedReadingBookFallback", language),
                                style = BookclubThemeValues.type.labelBold,
                                color = foreground,
                            )
                            Text(
                                sharedReadingVoteCount(copy, language, option.voteCount),
                                style = BookclubThemeValues.type.labelSmall,
                                color = foreground,
                            )
                        }
                        if (isSelected) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = foreground,
                                    modifier = Modifier.size(BookclubIconSize.medium),
                                )
                                Text(
                                    copy.text("sharedReadingPollYourVote", language),
                                    style = BookclubThemeValues.type.labelSmall,
                                    color = foreground,
                                )
                            }
                        } else {
                            SelectionIcon(SelectionGlyph.Radio, BookclubThemeValues.colors.outlineVariant)
                        }
                    }
                }
            }
        }

    }
}
