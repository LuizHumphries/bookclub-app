package com.bookclub.app.feature.communitynotes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** Previous, "Page N of M", Next: five notes per page. */
@Composable
internal fun CommunityNotesPager(
    page: Int,
    pageCount: Int,
    isLoading: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    val pageLabel = copy.text(
        "homePageOf",
        language,
        parameters = mapOf(
            "page" to page.toString(),
            "total" to pageCount.toString(),
        ),
    )
    // iOS keeps previous | label | next on one row; large font scales fall back to a stack.
    if (LocalDensity.current.fontScale >= BookclubLayout.accessibilityStackFontScale) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        ) {
            Text(
                pageLabel,
                modifier = Modifier.fillMaxWidth().testTag("community-notes.page"),
                style = BookclubThemeValues.type.labelBold,
                color = BookclubThemeValues.colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                BookclubButton(
                    label = copy.text("communityNotesPreviousPage", language),
                    onClick = onPrevious,
                    modifier = Modifier.weight(1f).testTag("community-notes.previous"),
                    variant = BookclubButtonVariant.Tonal,
                    size = BookclubButtonSize.Medium,
                    enabled = page > 1 && !isLoading,
                )
                BookclubButton(
                    label = copy.text("communityNotesNextPage", language),
                    onClick = onNext,
                    modifier = Modifier.weight(1f).testTag("community-notes.next"),
                    variant = BookclubButtonVariant.Tonal,
                    size = BookclubButtonSize.Medium,
                    enabled = page < pageCount && !isLoading,
                )
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BookclubButton(
                label = copy.text("communityNotesPreviousPage", language),
                onClick = onPrevious,
                modifier = Modifier.testTag("community-notes.previous"),
                variant = BookclubButtonVariant.Tonal,
                size = BookclubButtonSize.Medium,
                fullWidth = false,
                enabled = page > 1 && !isLoading,
                leadingIcon = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
            )
            Text(
                pageLabel,
                modifier = Modifier.weight(1f).testTag("community-notes.page"),
                style = BookclubThemeValues.type.labelBold,
                color = BookclubThemeValues.colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            BookclubButton(
                label = copy.text("communityNotesNextPage", language),
                onClick = onNext,
                modifier = Modifier.testTag("community-notes.next"),
                variant = BookclubButtonVariant.Tonal,
                size = BookclubButtonSize.Medium,
                fullWidth = false,
                enabled = page < pageCount && !isLoading,
            )
        }
    }
}
