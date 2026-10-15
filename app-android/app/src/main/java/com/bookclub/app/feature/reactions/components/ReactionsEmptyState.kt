package com.bookclub.app.feature.reactions.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.reactions.ReactionsScope
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ReactionsEmptyState(
    scope: ReactionsScope,
    copy: ProductCopy,
    language: ProductLanguage,
) {
    // intentionally no CTA: Add reaction is already the primary action above the feed when this route permits it.
    BookclubEmptyState(
        title = copy.text("reactionsEmptyTitle", language),
        body = copy.text(
            if (scope == ReactionsScope.Club) "reactionsClubEmptyBody" else "reactionsYoursEmptyBody",
            language,
        ),
        icon = Icons.Outlined.SentimentSatisfied,
        modifier = Modifier.padding(top = BookclubSpace.fieldGroup),
        accent = BookclubThemeValues.accents.amber,
    )
}
