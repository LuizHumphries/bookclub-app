package com.bookclub.app.feature.userbook.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.userbook.models.UserBookAnnotationKind
import com.bookclub.app.feature.userbook.models.APIUserBookAnnotation
import com.bookclub.app.feature.userbook.models.ReviewSaveResult
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubField
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/**
 * The Review editor: a text area for the whole book with its live counter, and one switch that
 * adds an anonymous copy on the book's page. A migrated Review keeps the length limit it arrived
 * with when that is above the standard 2,000 characters.
 */
@Composable
internal fun ReviewEditorSheet(
    copy: ProductCopy,
    language: ProductLanguage,
    bookTitle: String,
    editing: APIUserBookAnnotation?,
    onSave: (text: String, sharesAnonymously: Boolean, onResult: (ReviewSaveResult) -> Unit) -> Unit,
    onEditExistingReview: () -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf(editing?.text.orEmpty()) }
    var sharesAnonymously by remember { mutableStateOf(editing?.sharedWithCommunity ?: false) }
    var isSaving by remember { mutableStateOf(false) }
    var reviewExists by remember { mutableStateOf(false) }

    val limit = editing?.characterLimit ?: UserBookAnnotationKind.reviewLimit
    val trimmed = text.trim()
    val count = trimmed.codePointCount(0, trimmed.length)
    val isOverLimit = count > limit
    val title = copy.text(if (editing == null) "bookNewReviewTitle" else "bookReviewEdit", language)

    PersonalBookSheetFrame(
        onDismiss = { if (!isSaving) onDismiss() },
        tag = "review.composer.sheet",
        verticalSpacing = BookclubSpace.stackMd,
        fillMaxHeight = true,
        imePadding = true,
        dismissLocked = isSaving,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
            Text(
                title,
                modifier = Modifier.semantics { heading() },
                style = BookclubThemeValues.type.headlineSmall,
                color = BookclubThemeValues.colors.onSurface,
            )
            Text(
                bookTitle,
                style = BookclubThemeValues.type.labelSmall,
                color = BookclubThemeValues.colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
            BookclubField(
                label = copy.text("bookReviewLabel", language),
                placeholder = copy.text("bookReviewPlaceholder", language),
                value = text,
                onValueChange = { text = it },
                enabled = !isSaving,
                minLines = 4,
                maxLines = 8,
                modifier = Modifier.testTag("review.composer.text"),
            )
            Text(
                "$count / $limit",
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("review.composer.counter")
                    .semantics {
                        contentDescription = copy.text(
                            "reviewCounterAccessibility",
                            language,
                            parameters = mapOf("count" to count.toString(), "max" to limit.toString()),
                        )
                    },
                style = BookclubThemeValues.type.labelSmall,
                color = if (isOverLimit) BookclubThemeValues.colors.error else BookclubThemeValues.colors.onSurfaceVariant,
                textAlign = TextAlign.End,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = BookclubSpace.minimumTouchTarget)
                    .testTag("review.composer.share-anonymously")
                    .toggleable(
                        value = sharesAnonymously,
                        enabled = !isSaving,
                        role = Role.Switch,
                        onValueChange = { sharesAnonymously = it },
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
            ) {
                Text(
                    copy.text("reviewShareAnonymouslyLabel", language),
                    modifier = Modifier.weight(1f),
                    style = BookclubThemeValues.type.labelBold,
                )
                Switch(checked = sharesAnonymously, onCheckedChange = null, enabled = !isSaving)
            }
            Text(
                copy.text("reviewShareAnonymouslyHelp", language),
                style = BookclubThemeValues.type.labelSmall,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        }
        if (reviewExists) {
            BookclubNotice(copy.text("bookReviewExists", language), true)
            BookclubButton(
                label = copy.text("bookReviewEdit", language),
                onClick = onEditExistingReview,
                modifier = Modifier.testTag("review.composer.edit-existing"),
                variant = BookclubButtonVariant.Ghost,
                size = BookclubButtonSize.Medium,
            )
        }
        BookclubButton(
            label = copy.text("bookReviewSave", language),
            onClick = {
                if (isSaving) return@BookclubButton
                isSaving = true
                reviewExists = false
                onSave(trimmed, sharesAnonymously) { result ->
                    isSaving = false
                    when (result) {
                        ReviewSaveResult.Saved -> onDismiss()
                        ReviewSaveResult.ReviewExists -> reviewExists = true
                        ReviewSaveResult.Failed -> Unit
                    }
                }
            },
            modifier = Modifier.testTag("review.composer.save"),
            enabled = trimmed.isNotEmpty() && !isOverLimit && !isSaving,
            isLoading = isSaving,
        )
    }
}
