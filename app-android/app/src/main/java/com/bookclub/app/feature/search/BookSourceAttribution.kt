package com.bookclub.app.feature.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.search.models.BookSearchItem
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** The copy key that credits the provider a book row came from; manual and unknown sources credit nothing. */
internal fun bookSourceAttributionKey(source: BookSearchItem.Source): String? = when (source) {
    BookSearchItem.Source.GoogleBooks -> "bookSourceAttributionGoogleBooks"
    BookSearchItem.Source.OpenLibrary -> "bookSourceAttributionOpenLibrary"
    BookSearchItem.Source.Manual, is BookSearchItem.Source.Unknown -> null
}

/** One attribution line per provider present in a results list, in order of first appearance. */
internal fun bookSourceAttributionSources(items: List<BookSearchItem>): List<BookSearchItem.Source> =
    items.map(BookSearchItem::source).filter(BookSearchItem.Source::isProvider).distinct()

/** The quiet "Data: Google Books" line that credits the provider a book row came from. */
@Composable
internal fun BookSourceAttribution(source: BookSearchItem.Source, copy: ProductCopy, language: ProductLanguage) {
    val key = bookSourceAttributionKey(source) ?: return
    Text(
        copy.text(key, language),
        modifier = Modifier.fillMaxWidth().testTag("search.attribution.${source.rawValue}"),
        style = BookclubThemeValues.type.labelSmall,
        color = BookclubThemeValues.colors.onSurfaceVariant,
    )
}

@Composable
internal fun BookSourceAttributionList(items: List<BookSearchItem>, copy: ProductCopy, language: ProductLanguage) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
        bookSourceAttributionSources(items).forEach { BookSourceAttribution(it, copy, language) }
    }
}
