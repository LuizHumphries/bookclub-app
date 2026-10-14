package com.bookclub.app.feature.userbook

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.core.product.userbook.BookNoteDeletion
import com.bookclub.app.core.product.userbook.UserBookAnnotationAudience

@Composable
internal fun PersonalBookNoteRows(
    entry: LibraryEntry,
    limit: Int?,
    isWorking: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onOpenAudience: (annotationId: String?, initialAudience: UserBookAnnotationAudience, initialShared: Boolean) -> Unit,
    onDelete: (BookNoteDeletion) -> Unit,
) {
    // Reviews are presented in their own section and are not part of `entry.notes`.
    val textAnnotations = entry.noteAnnotations.filter { it.text != null && !it.isReview }
    entry.notes.forEachIndexed { index, note ->
        if (limit != null && index >= limit) return@forEachIndexed
        PersonalBookNoteCard(
            text = note,
            annotation = textAnnotations.getOrNull(index),
            index = index,
            notes = entry.notes,
            isWorking = isWorking,
            copy = copy,
            language = language,
            onOpenAudience = onOpenAudience,
            onDelete = onDelete,
        )
    }
}
