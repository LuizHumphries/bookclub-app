package com.bookclub.app.feature.sharedreading.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubBook
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.core.product.sharedreading.SharedReadingRound
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun SharedReadingParticipantSelectionSheet(
    round: SharedReadingRound,
    readingId: String,
    books: List<ClubBook>,
    library: List<LibraryBook>,
    allowsReadingImport: Boolean,
    deadlinePassed: Boolean,
    isMutating: Boolean,
    error: String?,
    copy: ProductCopy,
    language: ProductLanguage,
    onSelect: (String, String?) -> Unit,
    onDismiss: () -> Unit,
) {
    SharedReadingSelectionSheet(
        copy = copy,
        language = language,
        isMutating = isMutating,
        onDismiss = onDismiss,
        footer = {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !isMutating,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(copy.text("cancelAction", language))
            }
        },
    ) {
        Text(
            copy.text("sharedReadingParticipantTitle", language),
            style = BookclubThemeValues.type.headlineMedium,
        )
        Text(
            copy.text("sharedReadingParticipantBody", language),
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        SharedReadingParticipantSelectionOptions(
            round = round,
            readingId = readingId,
            books = books,
            library = library,
            allowsReadingImport = allowsReadingImport,
            deadlinePassed = deadlinePassed,
            isMutating = isMutating,
            error = error,
            copy = copy,
            language = language,
            onSelect = onSelect,
            showPendingLabel = false,
        )
    }
}
