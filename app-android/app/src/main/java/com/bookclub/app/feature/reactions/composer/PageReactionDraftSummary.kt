package com.bookclub.app.feature.reactions.composer

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.reactions.PageReactionContentInput
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun PageReactionDraftSummary(
    content: PageReactionContentInput,
    copy: ProductCopy,
    language: ProductLanguage,
) {
    when (content) {
        is PageReactionContentInput.Text -> Text(
            listOfNotNull(content.value, content.emoji).joinToString(" "),
            style = BookclubThemeValues.type.bodyLarge,
        )
        is PageReactionContentInput.Emoji -> Text(content.value, style = BookclubThemeValues.type.headlineLarge)
    }
}
