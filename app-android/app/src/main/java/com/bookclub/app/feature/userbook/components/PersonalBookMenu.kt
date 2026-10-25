package com.bookclub.app.feature.userbook.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.userbook.models.BookMenuAction
import com.bookclub.app.feature.userbook.models.bookMenuIcon
import com.bookclub.app.feature.userbook.models.bookMenuLabel
import com.bookclub.app.feature.userbook.models.bookMenuShowsRemoveSeparator
import com.bookclub.app.ui.components.BookclubDropdownMenuItem
import com.bookclub.app.ui.components.BookclubIconButton
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubThemeValues

/** The overflow action trailing the back header; swaps to a spinner while a mutation runs. */
@Composable
internal fun PersonalBookMenu(
    entry: LibraryBook,
    menuActions: List<BookMenuAction>,
    isWorking: Boolean,
    expanded: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    onExpandedChange: (Boolean) -> Unit,
    onCorrect: () -> Unit,
) {
    Box {
        if (isWorking) {
            CircularProgressIndicator(
                Modifier.size(BookclubIconSize.extraLarge),
                color = BookclubThemeValues.colors.primary,
            )
        } else {
            BookclubIconButton(
                icon = Icons.Outlined.MoreHoriz,
                contentDescription = copy.text("bookMoreActions", language),
                onClick = { onExpandedChange(true) },
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { onExpandedChange(false) }) {
            menuActions.forEach { action ->
                BookclubDropdownMenuItem(
                    label = bookMenuLabel(action, copy, language),
                    icon = bookMenuIcon(action),
                    onClick = {
                        onExpandedChange(false)
                        when (action) {
                            BookMenuAction.ReadAgain,
                            BookMenuAction.StartAgain -> actions.startOrResumeReading(entry.id)
                            BookMenuAction.DidNotFinish -> onCorrect()
                            is BookMenuAction.Move -> actions.transitionReading(entry.id, action.transition)
                        }
                    },
                )
            }
            if (bookMenuShowsRemoveSeparator(menuActions)) {
                HorizontalDivider()
            }
            BookclubDropdownMenuItem(
                label = copy.text("bookRemove", language),
                icon = Icons.Outlined.Delete,
                destructive = true,
                onClick = {
                    onExpandedChange(false)
                    actions.showSheet(ProductSheet.RemoveBook(entry.id))
                },
            )
        }
    }
}
