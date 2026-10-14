package com.bookclub.app.feature.userbook

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.core.product.userbook.AnnotationKind
import com.bookclub.app.core.product.userbook.BookNoteDeletion
import com.bookclub.app.core.product.userbook.UserBookAnnotationAudience
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** Notes / Reviews tabs and the selected tab's content. */
@Composable
internal fun PersonalBookNotesSection(
    entry: LibraryEntry,
    userBookId: String,
    selectedTab: String,
    isWorking: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    onTabChange: (String) -> Unit,
    onOpenAudience: (annotationId: String?, initialAudience: UserBookAnnotationAudience, initialShared: Boolean) -> Unit,
    onDelete: (BookNoteDeletion) -> Unit,
    onCompose: (kind: String) -> Unit,
    onViewAllNotes: () -> Unit,
    onViewReview: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                copy.text("bookNotesTitle", language),
                modifier = Modifier.weight(1f).semantics { heading() },
                style = BookclubThemeValues.type.headlineLarge,
                color = BookclubThemeValues.colors.onSurface,
            )
        }
        AnnotationKindTabs(
            selected = selectedTab,
            onSelect = onTabChange,
            noteLabel = copy.text("bookTabNotes", language),
            reviewLabel = copy.text("bookTabReviews", language),
            modifier = Modifier.testTag("annotations.tab"),
        )
        val canWrite = entry.notesLoaded && !isWorking
        if (selectedTab == AnnotationKind.REVIEW) {
            val review = entry.reviewAnnotation
            if (review != null) {
                PersonalBookReviewPreview(
                    review = review,
                    notes = entry.notes,
                    isWorking = isWorking,
                    copy = copy,
                    language = language,
                    onOpenAudience = onOpenAudience,
                    onDelete = onDelete,
                    onViewMore = onViewReview,
                )
            } else {
                PersonalBookReviewEmpty(canWrite, copy, language, onCreate = { onCompose(AnnotationKind.REVIEW) })
            }
        } else {
            PersonalBookNotesCard(
                entry = entry,
                userBookId = userBookId,
                canWrite = canWrite,
                isWorking = isWorking,
                copy = copy,
                language = language,
                actions = actions,
                onOpenAudience = onOpenAudience,
                onDelete = onDelete,
                onCreate = { onCompose(AnnotationKind.NOTE) },
                onViewMore = onViewAllNotes,
            )
        }
    }
}
