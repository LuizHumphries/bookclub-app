package com.bookclub.app.feature.userbook.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.userbook.BookNoteDeletion
import com.bookclub.app.core.product.userbook.UserBookAnnotation
import com.bookclub.app.core.product.userbook.UserBookAnnotationAudience
import com.bookclub.app.feature.userbook.models.noteAccent
import com.bookclub.app.feature.userbook.models.noteAudienceChipLabel
import com.bookclub.app.feature.userbook.models.notePrivacyIcon
import com.bookclub.app.ui.components.BookclubIconButton
import com.bookclub.app.ui.theme.BookclubAccent
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** One note or review card. Stateless: audience and delete requests go up through callbacks. */
@Composable
internal fun PersonalBookNoteCard(
    text: String,
    annotation: UserBookAnnotation?,
    index: Int,
    notes: List<String>,
    isWorking: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onOpenAudience: (annotationId: String?, initialAudience: UserBookAnnotationAudience, initialShared: Boolean) -> Unit,
    onDelete: (BookNoteDeletion) -> Unit,
    accentOverride: BookclubAccent? = null,
    onClick: (() -> Unit)? = null,
) {
    // Legacy notes (no annotation) keep the historical All clubs default; a saved note whose
    // audience is unknown or malformed fails closed to Only me, like iOS.
    val audience = when {
        annotation == null -> UserBookAnnotationAudience.AllClubs
        else -> annotation.audience ?: UserBookAnnotationAudience.Private
    }
    val accent = accentOverride ?: noteAccent(audience)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = BookclubSpace.micro)
            .clip(RoundedCornerShape(BookclubRadius.card))
            .then(if (onClick != null && !isWorking) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .background(accent.fill)
            .padding(BookclubSpace.stackSm),
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
        ) {
            Text(
                text,
                style = BookclubThemeValues.type.bodyMediumStrong,
                color = accent.ink,
            )
            val shared = annotation?.sharedWithCommunity ?: false
            val label = noteAudienceChipLabel(audience, shared, copy, language)
            PersonalBookAudienceChip(
                icon = notePrivacyIcon(audience.visibility),
                label = label,
                tint = accent.ink,
                contentDescription = copy.text(
                    "bookNoteAudienceAccessibility",
                    language,
                    parameters = mapOf("audience" to label),
                ),
                // Legacy notes may have text without the stable annotation
                // ID required by the audience PATCH endpoint.
                enabled = !isWorking && annotation != null,
                modifier = Modifier.testTag("note.audience.${annotation?.annotationId ?: "legacy"}"),
                onClick = {
                    onOpenAudience(annotation?.annotationId, audience, shared)
                },
            )
        }
        // Quiet by default: a destructive action should not out-shout the note it
        // belongs to. The confirmation dialog carries the weight.
        BookclubIconButton(
            icon = Icons.Outlined.Delete,
            contentDescription = copy.text("bookDeleteNote", language),
            onClick = {
                onDelete(
                    BookNoteDeletion(
                        index = index,
                        notes = notes,
                        annotationId = annotation?.annotationId,
                    ),
                )
            },
            enabled = !isWorking,
            tint = accent.ink,
        )
    }
}
