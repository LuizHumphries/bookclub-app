package com.bookclub.app.feature.clubs.vault

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** Previous / "page x of y" / next. */
@Composable
internal fun ClubEntriesPager(
    copy: ProductCopy,
    language: ProductLanguage,
    page: Int,
    pageCount: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            Text(
                copy.text(
                    "homePageOf",
                    language,
                    parameters = mapOf("page" to page.toString(), "total" to pageCount.toString()),
                ),
                modifier = Modifier.fillMaxWidth().testTag("club.entries.page"),
                style = BookclubThemeValues.type.labelBold,
                color = BookclubThemeValues.colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                BookclubButton(
                    label = copy.text("communityNotesPreviousPage", language),
                    onClick = onPrevious,
                    modifier = Modifier.weight(1f).testTag("club.entries.previous"),
                    variant = BookclubButtonVariant.Tonal,
                    size = BookclubButtonSize.Medium,
                    enabled = page > 1,
                )
                BookclubButton(
                    label = copy.text("communityNotesNextPage", language),
                    onClick = onNext,
                    modifier = Modifier.weight(1f).testTag("club.entries.next"),
                    variant = BookclubButtonVariant.Tonal,
                    size = BookclubButtonSize.Medium,
                    enabled = page < pageCount,
                )
            }
        }
}
