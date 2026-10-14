package com.bookclub.app.feature.userbook

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.core.product.userbook.BookNoteDeletion
import com.bookclub.app.core.product.userbook.UserBookAnnotationAudience
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun PersonalBookReviewSheet(
    entry: LibraryEntry,
    isWorking: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onDismiss: () -> Unit,
    onOpenAudience: (annotationId: String?, initialAudience: UserBookAnnotationAudience, initialShared: Boolean) -> Unit,
    onDelete: (BookNoteDeletion) -> Unit,
) {
    PersonalBookSheetFrame(
        onDismiss = onDismiss,
        tag = "review.sheet",
        verticalSpacing = BookclubSpace.stackSm,
    ) {
        Text(
            copy.text("bookReviewTitle", language),
            modifier = Modifier.semantics { heading() },
            style = BookclubThemeValues.type.headlineSmall,
            color = BookclubThemeValues.colors.onSurface,
        )
        entry.reviewAnnotation?.let { review ->
            val audience = review.audience ?: UserBookAnnotationAudience.Private
            PersonalBookNoteCard(
                text = review.text.orEmpty(),
                annotation = review,
                index = -1,
                notes = entry.notes,
                isWorking = isWorking,
                copy = copy,
                language = language,
                onOpenAudience = onOpenAudience,
                onDelete = onDelete,
                accentOverride = BookclubThemeValues.accents.lagoon,
                onClick = {
                    onDismiss()
                    onOpenAudience(review.annotationId, audience, review.sharedWithCommunity)
                },
            )
            BookclubButton(
                label = copy.text("bookEditReviewShort", language),
                onClick = {
                    onDismiss()
                    onOpenAudience(review.annotationId, audience, review.sharedWithCommunity)
                },
                modifier = Modifier.testTag("review.sheet.edit"),
                variant = BookclubButtonVariant.Ghost,
                size = BookclubButtonSize.Medium,
                enabled = !isWorking,
            )
        }
    }
}
