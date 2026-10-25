package com.bookclub.app.feature.streak

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** One selectable book of the day-log sheet; stateless, selection is reported through [onSelect]. */
@Composable
internal fun StreakDayLogBookRow(
    entry: LibraryBook,
    isSelected: Boolean,
    enabled: Boolean,
    onSelect: () -> Unit,
) {
    val colors = BookclubThemeValues.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = BookclubSpace.minimumTouchTarget)
            .testTag("home.streak.daylog.book.${entry.id}")
            .semantics(mergeDescendants = true) {
                role = Role.RadioButton
                this.selected = isSelected
                contentDescription = entry.book.title
            }
            .clickable(enabled = enabled, onClick = onSelect),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
    ) {
        Icon(
            if (isSelected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (isSelected) colors.primary else colors.onSurfaceVariant,
        )
        Column(Modifier.weight(1f)) {
            Text(
                entry.book.title,
                style = BookclubThemeValues.type.labelBold,
                color = colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                entry.book.authors.joinToString(", "),
                style = BookclubThemeValues.type.labelSmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
