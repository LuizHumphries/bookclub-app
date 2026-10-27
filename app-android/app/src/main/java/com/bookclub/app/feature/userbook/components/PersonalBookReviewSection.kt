package com.bookclub.app.feature.userbook.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.userbook.models.APIUserBookAnnotation
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** "Review": heading plus the reader's one Review, or the invitation to write it. */
@Composable
internal fun PersonalBookReviewSection(
    entry: LibraryBook,
    notesLoadFailed: Boolean,
    isWorking: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onEdit: (APIUserBookAnnotation) -> Unit,
    onCreate: () -> Unit,
    onDelete: (APIUserBookAnnotation) -> Unit,
    onViewMore: () -> Unit,
    onRetry: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        Text(
            copy.text("bookReviewSectionTitle", language),
            modifier = Modifier.semantics { heading() },
            style = BookclubThemeValues.type.headlineLarge,
            color = BookclubThemeValues.colors.onSurface,
        )
        val review = entry.reviewAnnotation
        if (review != null) {
            PersonalBookReviewPreview(
                review = review,
                isWorking = isWorking,
                copy = copy,
                language = language,
                onEdit = { onEdit(review) },
                onDelete = { onDelete(review) },
                onViewMore = onViewMore,
            )
        } else if (notesLoadFailed) {
            BookclubNotice(copy.text("bookLoadFailed", language), true)
            BookclubButton(
                label = copy.text("libraryRetry", language),
                onClick = onRetry,
                variant = BookclubButtonVariant.Text,
            )
        } else {
            PersonalBookReviewEmpty(entry.notesLoaded && !isWorking, copy, language, onCreate = onCreate)
        }
    }
}
