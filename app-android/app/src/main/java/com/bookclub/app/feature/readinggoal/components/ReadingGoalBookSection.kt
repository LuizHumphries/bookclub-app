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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.readinggoal.models.ReadingGoalBook
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubChip
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubSectionTitle
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** One list of goal books, filtered by completion in the selected year. */
@Composable
internal fun ReadingGoalBookSection(books: List<ReadingGoalBook>, copy: BookclubCopy, onOpen: (String) -> Unit) {
    var showRead by remember { mutableStateOf(false) }
    val visibleBooks = books.filter { it.finishedInGoalYear == showRead }
    Column(Modifier.testTag("reading-goal.books"), verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        BookclubSectionTitle(copy.text("readingGoalSelectedBooks"))
        Text(copy.text("readingGoalSelectionHint"), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            BookclubChip(label = copy.text("readingGoalToReadTab"), selected = !showRead,
                onClick = { showRead = false }, modifier = Modifier.testTag("reading-goal.tab.to-read"))
            BookclubChip(label = copy.text("readingGoalReadTab"), selected = showRead,
                onClick = { showRead = true }, modifier = Modifier.testTag("reading-goal.tab.read"))
        }
        if (visibleBooks.isEmpty()) {
            Text(copy.text(if (showRead) "readingGoalNoBooksRead" else "readingGoalNoBooksToRead"),
                style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
        } else {
            BookclubCard(contentPadding = BookclubSpace.zero, contentSpacing = BookclubSpace.zero) {
                visibleBooks.forEachIndexed { index, book ->
                    Row(
                        modifier = Modifier.fillMaxWidth().bookclubPress(role = Role.Button, onClick = { onOpen(book.userBookId) })
                            .padding(BookclubSpace.stackSm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                    ) {
                        BookclubCover(book.title, book.coverUrl, width = BookclubCoverMetric.smallWidth)
                        Text(book.title, Modifier.weight(1f), style = BookclubThemeValues.type.labelBold, color = BookclubThemeValues.colors.onSurface)
                        Icon(Icons.AutoMirrored.Outlined.ArrowForwardIos, contentDescription = null, tint = BookclubThemeValues.colors.onSurfaceVariant)
                    }
                    if (index < visibleBooks.lastIndex) HorizontalDivider(
                        modifier = Modifier.padding(start = BookclubSpace.cardPaddingLg),
                        color = BookclubThemeValues.colors.outlineVariant,
                    )
                }
            }
        }
    }
}
