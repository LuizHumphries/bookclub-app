package com.bookclub.app.feature.sharedreading.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.feature.clubs.models.APIClubBook
import com.bookclub.app.feature.clubs.services.ClubReadingSelection
import com.bookclub.app.feature.userbook.models.APIReadingRecord
import com.bookclub.app.ui.*
import com.bookclub.app.ui.theme.*

@Composable
internal fun SharedReadingParticipantSelectionSheet(book: APIClubBook?, records: List<APIReadingRecord>, preferredRecordID: String?,
    deadlinePassed: Boolean, isSubmitting: Boolean, errorMessage: String?, onSelect: suspend (ClubReadingSelection, String?) -> Boolean,
    onSelectionSucceeded: (() -> Unit)? = null) {
    val copy = LocalProductCopy.current.bookclubCopy(LocalAppSettings.current.language)
    val dismiss = LocalDismiss.current
    SharedReadingSelectionSheet(copy, isSubmitting, dismiss) {
        book?.let { SharedReadingBookOption(it) }
        Text(copy.text("sharedReadingParticipantTitle"), style = BookclubThemeValues.type.headlineMedium)
        Text(copy.text("sharedReadingParticipantBody"), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
        SharedReadingParticipantSelectionOptions(records, preferredRecordID, deadlinePassed, isSubmitting, errorMessage, copy, onSelect) {
            onSelectionSucceeded?.invoke(); dismiss()
        }
    }
}
