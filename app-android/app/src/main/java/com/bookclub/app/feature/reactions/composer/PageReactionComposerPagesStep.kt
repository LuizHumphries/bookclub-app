package com.bookclub.app.feature.reactions.composer

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.focus.FocusRequester
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun PageReactionComposerPagesStep(
    pageCount: Int,
    startPage: String,
    parsedStart: Int?,
    pagesValid: Boolean,
    enabled: Boolean,
    focusRequester: FocusRequester,
    copy: ProductCopy,
    language: ProductLanguage,
    onStartPageChange: (String) -> Unit,
) {
    Text(copy.text("reactionsPagesStep", language), style = BookclubThemeValues.type.headlineSmall)
    Text(
        copy.text(
            "reactionsPageBounds",
            language,
            parameters = mapOf("count" to pageCount.toString()),
        ),
        style = BookclubThemeValues.type.bodyMedium,
        color = BookclubThemeValues.colors.onSurfaceVariant,
    )
    PageReactionNumberField(
        label = copy.text("reactionsPagePlaceholder", language),
        value = startPage,
        onValueChange = { onStartPageChange(it.filter(Char::isDigit).take(8)) },
        isError = startPage.isNotBlank() && (parsedStart == null || parsedStart !in 1..pageCount),
        enabled = enabled,
        accent = BookclubThemeValues.accents.amber,
        prominent = true,
        focusRequester = focusRequester,
    )
    if (startPage.isNotBlank() && !pagesValid) {
        Text(copy.text("reactionsPageInvalid", language), color = BookclubThemeValues.colors.error)
    }
}
