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
internal fun PersonalBookAllNotesSheet(
    entry: LibraryEntry,
    isWorking: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onDismiss: () -> Unit,
    onWrite: () -> Unit,
    onOpenAudience: (annotationId: String?, initialAudience: UserBookAnnotationAudience, initialShared: Boolean) -> Unit,
    onDelete: (BookNoteDeletion) -> Unit,
) {
    PersonalBookSheetFrame(
        onDismiss = onDismiss,
        tag = "notes.all.sheet",
        verticalSpacing = BookclubSpace.stackSm,
    ) {
        Text(
            copy.text("bookNotesAllTitle", language),
            modifier = Modifier.semantics { heading() },
            style = BookclubThemeValues.type.headlineSmall,
            color = BookclubThemeValues.colors.onSurface,
        )
        BookclubButton(
            label = copy.text("bookWriteNote", language),
            onClick = onWrite,
            modifier = Modifier.testTag("notes.write"),
            variant = BookclubButtonVariant.Ghost,
            size = BookclubButtonSize.Medium,
            enabled = entry.notesLoaded && !isWorking,
        )
        PersonalBookNoteRows(entry, null, isWorking, copy, language, onOpenAudience, onDelete)
    }
}
