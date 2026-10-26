package com.bookclub.app.feature.userbook.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import com.bookclub.app.feature.userbook.models.BookMenuAction
import com.bookclub.app.feature.userbook.models.PersonalBookMenuItem
import com.bookclub.app.ui.components.BookclubDropdownMenuItem
import com.bookclub.app.ui.components.BookclubIconButton
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubThemeValues

/** The ellipsis menu: status moves followed by Remove. */
@Composable
internal fun PersonalBookMenu(
    items: List<PersonalBookMenuItem>,
    isWorking: Boolean,
    moreLabel: String,
    removeLabel: String,
    onAction: (BookMenuAction) -> Unit,
    onRemove: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        BookclubIconButton(
            icon = Icons.Outlined.MoreHoriz,
            contentDescription = moreLabel,
            onClick = { expanded = true },
            enabled = !isWorking,
            modifier = Modifier.alpha(if (isWorking) 0f else 1f),
        )
        if (isWorking) {
            CircularProgressIndicator(
                Modifier.size(BookclubIconSize.extraLarge),
                color = BookclubThemeValues.colors.primary,
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            items.forEach { item ->
                BookclubDropdownMenuItem(
                    label = item.label,
                    icon = menuIcon(item.symbol),
                    enabled = !isWorking,
                    onClick = {
                        expanded = false
                        onAction(item.action)
                    },
                )
            }
            HorizontalDivider()
            BookclubDropdownMenuItem(
                label = removeLabel,
                icon = Icons.Outlined.Delete,
                destructive = true,
                enabled = !isWorking,
                onClick = {
                    expanded = false
                    onRemove()
                },
            )
        }
    }
}

private fun menuIcon(symbol: String) = when (symbol) {
    "checkmark" -> Icons.Outlined.CheckCircle
    "pause" -> Icons.Outlined.Pause
    "play" -> Icons.Outlined.PlayArrow
    "xmark" -> Icons.Outlined.StopCircle
    "book.closed" -> Icons.Outlined.Book
    "arrow.counterclockwise" -> Icons.Outlined.Replay
    else -> Icons.Outlined.Replay
}
