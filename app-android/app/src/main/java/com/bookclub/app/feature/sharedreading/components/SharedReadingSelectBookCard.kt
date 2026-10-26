package com.bookclub.app.feature.sharedreading.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun SharedReadingSelectBookCard(
    copy: BookclubCopy,
    canAddBook: Boolean,
    isSubmitting: Boolean,
    onAddBook: () -> Unit,
) {
    SelectionSurface {
        Column(
            Modifier.padding(BookclubSpace.cardPaddingLg),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                Text(
                    copy.text("sharedReadingSelectBook"),
                    style = BookclubThemeValues.type.headlineMedium,
                )
                Text(
                    copy.text("sharedReadingNoEligibleBooks"),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
            if (canAddBook) {
                BookclubButton(
                    label = copy.text("clubAddBookAction"),
                    onClick = onAddBook,
                    enabled = !isSubmitting,
                    isLoading = isSubmitting,
                    size = BookclubButtonSize.Medium,
                    leadingIcon = Icons.Outlined.Add,
                )
            }
        }
    }
}
