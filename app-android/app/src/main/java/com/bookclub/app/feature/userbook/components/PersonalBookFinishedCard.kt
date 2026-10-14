package com.bookclub.app.feature.userbook.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.feature.userbook.models.readingDurationText
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
@Composable
internal fun PersonalBookFinishedCard(
    entry: LibraryEntry,
    copy: ProductCopy,
    language: ProductLanguage,
    isWorking: Boolean,
    actions: BookclubActions,
    onCorrect: () -> Unit,
    onDeletePending: () -> Unit,
) {
    BookclubCard(
        contentPadding = BookclubSpace.cardPadding,
        containerColor = BookclubThemeValues.colors.tertiaryTint10,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.Top) {
            Icon(
                Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = BookclubThemeValues.colors.tertiary,
                modifier = Modifier.size(BookclubIconSize.extraLarge),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                Text(copy.text("bookFinishedTitle", language), style = BookclubThemeValues.type.headlineSmall)
                entry.currentRecord?.let { readingDurationText(it, copy, language) }?.let { duration ->
                    Text(
                        copy.text("bookFinishedIn", language, parameters = mapOf("duration" to duration)),
                        style = BookclubThemeValues.type.bodyMedium,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                }
            }
        }
        Text(
            copy.text("bookFinishedEditable", language),
            style = BookclubThemeValues.type.labelSmall,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            if (entry.currentRecord?.confirmationPending == true) {
                BookclubButton(
                    copy.text("bookConfirmImportedReading", language),
                    onClick = {
                        entry.currentRecord.let { actions.confirmImportedReadingRecord(it.id) }
                    },
                    variant = BookclubButtonVariant.Tonal,
                    size = BookclubButtonSize.Medium,
                    enabled = !isWorking,
                )
                BookclubButton(
                    copy.text("bookRejectImportedReading", language),
                    onClick = onDeletePending,
                    variant = BookclubButtonVariant.Ghost,
                    size = BookclubButtonSize.Medium,
                    enabled = !isWorking,
                )
            }
            BookclubButton(
                copy.text("bookReadAgain", language),
                onClick = { actions.startOrResumeReading(entry.id) },
                leadingIcon = Icons.Outlined.Book,
                variant = BookclubButtonVariant.Solid,
                size = BookclubButtonSize.Medium,
                enabled = !isWorking,
            )
            BookclubButton(
                copy.text("bookDidNotFinish", language),
                onClick = onCorrect,
                leadingIcon = Icons.Outlined.Replay,
                variant = BookclubButtonVariant.Ghost,
                size = BookclubButtonSize.Medium,
                enabled = !isWorking,
            )
        }
    }
}
