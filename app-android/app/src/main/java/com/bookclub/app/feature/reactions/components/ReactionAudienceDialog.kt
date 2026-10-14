package com.bookclub.app.feature.reactions.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.selected
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubBookAudienceOption
import com.bookclub.app.core.product.userbook.UserBookAnnotation
import com.bookclub.app.core.product.userbook.UserBookAnnotationAudience
import com.bookclub.app.core.product.userbook.UserBookAnnotationVisibility
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ReactionAudienceDialog(
    annotation: com.bookclub.app.core.product.userbook.UserBookAnnotation?,
    options: List<ClubBookAudienceOption>,
    isLoading: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onDismiss: () -> Unit,
    onApply: (UserBookAnnotationAudience) -> Unit,
) {
    if (annotation == null) return
    var visibility by remember(annotation.annotationId) {
        mutableStateOf(annotation.audience?.visibility ?: UserBookAnnotationVisibility.Private)
    }
    var selectedIDs by remember(annotation.annotationId) {
        mutableStateOf(annotation.audience?.canonicalClubBookIds?.toSet().orEmpty())
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(copy.text("bookNoteAudienceTitle", language)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                AudienceChoice(
                    label = copy.text("bookNoteAudienceAllClubs", language),
                    selected = visibility == UserBookAnnotationVisibility.AllClubs,
                    onClick = { visibility = UserBookAnnotationVisibility.AllClubs },
                    icon = Icons.Outlined.Public,
                )
                AudienceChoice(
                    label = copy.text("bookNoteAudiencePrivate", language),
                    selected = visibility == UserBookAnnotationVisibility.Private,
                    onClick = { visibility = UserBookAnnotationVisibility.Private },
                    icon = Icons.Outlined.Lock,
                )
                AudienceChoice(
                    label = copy.text("bookNoteAudiencePerClub", language),
                    selected = visibility == UserBookAnnotationVisibility.Club,
                    onClick = { visibility = UserBookAnnotationVisibility.Club },
                    icon = Icons.Outlined.Groups,
                )
                if (visibility == UserBookAnnotationVisibility.Club) {
                    if (isLoading) {
                        Text(copy.text("bookNoteAudienceLoading", language), style = BookclubThemeValues.type.bodyMedium)
                    } else if (options.isEmpty()) {
                        Text(copy.text("bookNoteAudienceNoClubs", language), style = BookclubThemeValues.type.bodyMedium)
                    } else {
                        options.forEach { option ->
                            AudienceChoice(
                                label = option.clubName,
                                selected = option.clubBookId in selectedIDs,
                                onClick = {
                                    selectedIDs = if (option.clubBookId in selectedIDs) {
                                        selectedIDs - option.clubBookId
                                    } else {
                                        selectedIDs + option.clubBookId
                                    }
                                },
                                icon = Icons.Outlined.Groups,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isLoading && (visibility != UserBookAnnotationVisibility.Club || selectedIDs.isNotEmpty()),
                onClick = {
                    val audience = when (visibility) {
                        UserBookAnnotationVisibility.AllClubs -> UserBookAnnotationAudience.AllClubs
                        UserBookAnnotationVisibility.Private -> UserBookAnnotationAudience.Private
                        UserBookAnnotationVisibility.Club -> UserBookAnnotationAudience.selectedClubs(selectedIDs.toList())
                        UserBookAnnotationVisibility.Unknown -> UserBookAnnotationAudience.Private
                    }
                    onApply(audience)
                },
            ) { Text(copy.text("bookNoteAudienceDone", language)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(copy.text("bookCancel", language)) } },
    )
}
