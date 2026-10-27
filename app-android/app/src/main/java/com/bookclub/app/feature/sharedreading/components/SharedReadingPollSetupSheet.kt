package com.bookclub.app.feature.sharedreading.components

import androidx.compose.material3.Text
import androidx.compose.runtime.*
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.feature.clubs.models.APIClubBook
import com.bookclub.app.feature.sharedreading.models.SharedReadingPollSelection
import com.bookclub.app.ui.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.BookclubThemeValues
import kotlinx.coroutines.launch

@Composable
internal fun SharedReadingPollSetupSheet(books: List<APIClubBook>, isSubmitting: Boolean,
    onConfirm: suspend (List<String>) -> Boolean) {
    val copy = LocalProductCopy.current.bookclubCopy(LocalAppSettings.current.language)
    val dismiss = LocalDismiss.current; val scope = LocalBookclubTaskScope.current
    var didFail by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    val candidates = SharedReadingPollSelection.candidates(books)
    val disabled = isSaving || isSubmitting
    SharedReadingSelectionSheet(copy, disabled, dismiss, footer = {
        BookclubButton(copy.text("sharedReadingPollOpenAction"), {
            val selection = candidates.map(APIClubBook::id)
            if (selection.size in 2..4 && !disabled) {
                isSaving = true; didFail = false
                scope.launch {
                    val succeeded = onConfirm(selection); isSaving = false
                    if (succeeded) dismiss() else didFail = true
                }
            }
        }, isLoading = disabled, enabled = candidates.size >= 2 && !disabled)
    }) {
        Text(copy.text("sharedReadingPollSetupTitle"), style = BookclubThemeValues.type.headlineLarge)
        Text(copy.text("sharedReadingPollSetupBody"), style = BookclubThemeValues.type.bodyMedium)
        if (didFail) BookclubNotice(copy.text("sharedReadingPollCreateFailed"), true)
        if (candidates.size < 2) BookclubNotice(copy.text("sharedReadingPollNeedsBooks"))
        candidates.forEach { SharedReadingBookOption(it) }
    }
}
