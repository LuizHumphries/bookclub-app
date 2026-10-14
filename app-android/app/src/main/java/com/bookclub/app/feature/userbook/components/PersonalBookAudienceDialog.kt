package com.bookclub.app.feature.userbook.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubBookAudienceOption
import com.bookclub.app.core.product.userbook.UserBookAnnotationAudience
import com.bookclub.app.core.product.userbook.UserBookAnnotationVisibility

/** Hoisted state for the note/review audience dialog and its apply-then-close handshake. */
@Stable
internal class PersonalBookAudienceDialogState {
    var open by mutableStateOf(false)
    var applying by mutableStateOf(false)
    var observedWorking by mutableStateOf(false)
    var initialAudience by mutableStateOf<UserBookAnnotationAudience>(UserBookAnnotationAudience.AllClubs)
    var initialShared by mutableStateOf(false)
    var annotationId by mutableStateOf<String?>(null)

    fun open(
        annotationId: String?,
        initialAudience: UserBookAnnotationAudience,
        initialShared: Boolean,
        actions: BookclubActions,
        userBookId: String,
    ) {
        applying = false
        observedWorking = false
        this.annotationId = annotationId
        this.initialAudience = initialAudience
        this.initialShared = initialShared
        actions.loadAnnotationAudienceOptions(userBookId, false)
        open = true
    }
}

/** Closes the dialog once the in-flight audience update finishes without an error. */
@Composable
internal fun PersonalBookAudienceDialogEffect(
    dialog: PersonalBookAudienceDialogState,
    isWorking: Boolean,
    error: String?,
) {
    LaunchedEffect(dialog.applying, isWorking, error) {
        if (!dialog.applying) return@LaunchedEffect
        if (isWorking) {
            dialog.observedWorking = true
        } else if (dialog.observedWorking) {
            dialog.applying = false
            dialog.observedWorking = false
            if (error == null) {
                dialog.open = false
            }
        }
    }
}

@Composable
internal fun PersonalBookAudienceDialog(
    dialog: PersonalBookAudienceDialogState,
    userBookId: String,
    options: List<ClubBookAudienceOption>,
    isLoading: Boolean,
    isWorking: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    UserBookNoteAudienceEditor(
        copy = copy,
        language = language,
        options = options,
        isLoading = isLoading,
        initialAudience = dialog.initialAudience,
        initialShared = dialog.initialShared,
        isApplying = dialog.applying || isWorking,
        onApply = { audience, shared ->
            val annotationId = dialog.annotationId
            val audienceChanged = audience != dialog.initialAudience
            val sharedChanged = shared != dialog.initialShared
            val effectiveAudience = if (audienceChanged) audience else null
            // A private note can never be shared; the server already cleared the flag.
            val effectiveShared = if (
                audience.visibility != UserBookAnnotationVisibility.Private &&
                (sharedChanged || audienceChanged && shared)
            ) shared else null
            if (annotationId == null) return@UserBookNoteAudienceEditor
            if (effectiveAudience == null && effectiveShared == null) {
                dialog.open = false
            } else {
                dialog.observedWorking = false
                dialog.applying = true
                actions.updateBookNoteAudienceAndSharing(userBookId, annotationId, effectiveAudience, effectiveShared)
            }
        },
        onDismiss = {
            if (!dialog.applying && !isWorking) {
                dialog.observedWorking = false
                dialog.open = false
            }
        },
    )
}
