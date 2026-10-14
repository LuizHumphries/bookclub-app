package com.bookclub.app.feature.communitynotes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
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
    // The page label sits above the buttons so large font scales and longer
    // Portuguese labels never squeeze it.
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
    ) {
        Text(
            copy.text(
                "homePageOf",
                language,
                parameters = mapOf(
                    "page" to page.toString(),
                    "total" to pageCount.toString(),
                ),
            ),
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
}
