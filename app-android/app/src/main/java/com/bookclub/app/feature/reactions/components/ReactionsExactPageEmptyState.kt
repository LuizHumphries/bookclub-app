package com.bookclub.app.feature.reactions.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ReactionsExactPageEmptyState(
    page: Long,
    copy: ProductCopy,
    language: ProductLanguage,
    onShowAll: () -> Unit,
) {
    BookclubEmptyState(
        title = copy.text(
            "reactionsEmptyTitle",
            language,
        ),
        body = copy.text(
            "reactionsNoPage",
            language,
            parameters = mapOf("page" to page.toString()),
        ),
        icon = Icons.Outlined.SentimentSatisfied,
        modifier = Modifier.padding(top = BookclubSpace.pageSection),
        accent = BookclubThemeValues.accents.amber,
        action = copy.text("reactionsShowAll", language),
        onAction = onShowAll,
        actionVariant = BookclubButtonVariant.Text,
    )
}
