package com.bookclub.app.feature.sharedreading.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CallMerge
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.services.ClubReadingSelection
import com.bookclub.app.feature.userbook.models.APIReadingRecord
import com.bookclub.app.feature.userbook.models.ReadingStatus
import com.bookclub.app.ui.LocalBookclubTaskScope
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
internal fun SharedReadingParticipantSelectionOptions(records: List<APIReadingRecord>, preferredRecordID: String?, deadlinePassed: Boolean,
    isSubmitting: Boolean, errorMessage: String?, copy: BookclubCopy, onSelect: suspend (ClubReadingSelection, String?) -> Boolean,
    onSelectionSucceeded: (() -> Unit)? = null) {
    val scope = LocalBookclubTaskScope.current
    var isSaving by remember { mutableStateOf(false) }
    var didFail by remember { mutableStateOf(false) }
    var lastSelection by remember { mutableStateOf<Pair<ClubReadingSelection, String?>?>(null) }
    val disabled = isSubmitting || isSaving
    val primary = records.firstOrNull { it.id == preferredRecordID } ?: records.firstOrNull()
    fun choose(selection: ClubReadingSelection, id: String?) {
        if (disabled) return
        didFail = false; lastSelection = selection to id; isSaving = true
        scope.launch {
            val succeeded = onSelect(selection, id)
            isSaving = false
            if (succeeded) onSelectionSucceeded?.invoke() else didFail = true
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        if (errorMessage != null) BookclubNotice(errorMessage, true)
        else if (didFail) BookclubNotice(copy.text("sharedReadingUpdateFailed"), true)
        if (didFail) lastSelection?.let { held -> BookclubButton(copy.retryAction, { choose(held.first, held.second) },
            variant = BookclubButtonVariant.Tonal, size = BookclubButtonSize.Medium, enabled = !disabled) }
        if (deadlinePassed) BookclubNotice(copy.text("sharedReadingDeadlinePassed"))
        primary?.let { record -> SharedReadingChoiceButton(copy.text("sharedReadingUseExistingReading"),
            copy.text("sharedReadingUseExistingReadingDetail", parameters = mapOf("pages" to record.currentPage.toString(), "total" to record.pageCount.toString())),
            Icons.Outlined.CallMerge, SharedReadingChoiceTone.Existing, isSaving && lastSelection == (ClubReadingSelection.ImportExisting to record.id),
            { choose(ClubReadingSelection.ImportExisting, record.id) }, !disabled) }
        if (!deadlinePassed) SharedReadingChoiceButton(copy.text("sharedReadingStartNew"), copy.text("sharedReadingStartNewDetail"), Icons.Outlined.MenuBook,
            SharedReadingChoiceTone.New, isSaving && lastSelection == (ClubReadingSelection.StartNew to null), { choose(ClubReadingSelection.StartNew, null) }, !disabled)
        val others = records.filter { it.id != primary?.id }
        if (others.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            Text(copy.text("sharedReadingOtherCycles"), style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
            others.forEach { record ->
                val status = copy.text(when (record.status) {
                    ReadingStatus.reading -> "bookStatusReading"
                    ReadingStatus.paused -> "bookStatusPaused"
                    ReadingStatus.completed -> "clubReadingFinished"
                    ReadingStatus.abandoned, ReadingStatus.unknown -> "clubReadingUnavailable"
                })
                val date = runCatching { DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
                    .withLocale(Locale.forLanguageTag(copy.language.tag)).format(Instant.parse(record.updatedAt).atZone(ZoneId.systemDefault())) }.getOrDefault(record.updatedAt)
                BookclubButton(copy.text("sharedReadingImportRecord", parameters = mapOf("status" to status, "date" to date)),
                    { choose(ClubReadingSelection.ImportExisting, record.id) }, variant = BookclubButtonVariant.Ghost,
                    size = BookclubButtonSize.Medium, enabled = !disabled)
            }
        }
    }
}
