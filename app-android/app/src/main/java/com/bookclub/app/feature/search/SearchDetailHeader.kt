package com.bookclub.app.feature.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.search.models.BookSearchItem
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** Cover, title, subtitle and the author links at the top of the book details page. */
@Composable
internal fun SearchDetailHeader(
    item: BookSearchItem,
    copy: ProductCopy,
    language: ProductLanguage,
    showsAddAction: Boolean,
    onSelectAuthor: (String) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.Top) {
        BookclubCover(
            item.title,
            item.coverURL?.toString(),
            width = BookclubCoverMetric.largeWidth,
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            Text(item.title, style = BookclubThemeValues.type.headlineLarge)
            item.subtitle?.takeIf(String::isNotBlank)?.let {
                Text(it, style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
            }
            if (item.authors.isEmpty() || !showsAddAction) {
                Text(
                    item.authorLine,
                    style = BookclubThemeValues.type.labelBold,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                    item.authors.forEach { author ->
                        Text(
                            author,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = BookclubSpace.minimumTouchTarget)
                                .bookclubPress(role = Role.Button) {
                                    onSelectAuthor(author)
                                }
                                .semantics {
                                    contentDescription = copy.text(
                                        "searchAuthorAction",
                                        language,
                                        parameters = mapOf("author" to author),
                                    )
                                },
                            style = BookclubThemeValues.type.labelBold,
                            color = BookclubThemeValues.colors.primary,
                        )
                    }
                }
            }
        }
    }
}
