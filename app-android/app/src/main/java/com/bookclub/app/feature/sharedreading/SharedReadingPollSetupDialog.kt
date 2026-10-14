package com.bookclub.app.feature.sharedreading

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubBook
import com.bookclub.app.ui.components.BookclubButton

@Composable
internal fun SharedReadingPollSetupDialog(
    books: List<ClubBook>, isMutating: Boolean, copy: ProductCopy, language: ProductLanguage,
    error: String? = null, onConfirm: (List<String>) -> Unit, onDismiss: () -> Unit,
) {
    val candidates = sharedReadingPollCandidates(books)
    SharedReadingSelectionSheet(
        copy, language, isMutating, onDismiss,
        footer = {
            BookclubButton(copy.text("sharedReadingPollOpenAction", language), enabled = candidates.size >= 2 && !isMutating, isLoading = isMutating, onClick = { onConfirm(candidates.map(ClubBook::id)) })
        },
    ) {
        SharedReadingPollSetupContent(candidates, copy, language, error)
    }
}
