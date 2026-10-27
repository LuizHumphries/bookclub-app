package com.bookclub.app.feature.clubs.create

import com.bookclub.app.feature.library.store.createClub
import com.bookclub.app.feature.clubs.create.components.ClubAvatarPicker
import com.bookclub.app.feature.clubs.create.components.ClubCreateFields
import com.bookclub.app.feature.clubs.create.components.ClubCreateField
import com.bookclub.app.feature.clubs.create.components.ClubCreateHeader
import com.bookclub.app.feature.clubs.create.components.ClubCreateRulesSection
import com.bookclub.app.feature.clubs.create.components.ClubRulesInfoSheet

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.core.copy.clubLimitSheetBody
import com.bookclub.app.ui.LocalAccountCapacityLimits
import com.bookclub.app.feature.clubs.books.models.clubCreateErrorMessage
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.feature.library.store.LibraryStore
import com.bookclub.app.feature.clubs.detail.models.ClubLateJoinPolicy
import com.bookclub.app.feature.clubs.services.contract.ClubReadingMode
import com.bookclub.app.ui.LocalBookclubTaskScope
import com.bookclub.app.ui.LocalDismiss
import com.bookclub.app.ui.LocalProductCopy
import com.bookclub.app.ui.LocalProductLanguage
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.PageBackdrop
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** State and save belong to this presentation, matching CreateClubView on iOS. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CreateClubView(store: LibraryStore, onCreated: ((String) -> Unit)? = null) {
    val catalog = LocalProductCopy.current
    val language = LocalProductLanguage.current
    val copy = catalog.bookclubCopy(language)
    val dismiss = LocalDismiss.current
    val accountLimits = LocalAccountCapacityLimits.current
    val scope = LocalBookclubTaskScope.current
    val nameState = remember { mutableStateOf("") }
    var name by nameState
    val descriptionState = remember { mutableStateOf("") }
    var description by descriptionState
    val avatarPresetState = remember { mutableStateOf<String?>(null) }
    var avatarPreset by avatarPresetState
    var isShowingRulesInfo by remember { mutableStateOf(false) }
    val allowsReadingImportState = remember { mutableStateOf(true) }
    var allowsReadingImport by allowsReadingImportState
    val readingModeState = remember { mutableStateOf(ClubReadingMode.SharedReading) }
    var readingMode by readingModeState
    val sharedReadingDurationDaysState = remember { mutableStateOf(30) }
    var sharedReadingDurationDays by sharedReadingDurationDaysState
    val lateJoinPolicyState = remember { mutableStateOf(ClubLateJoinPolicy.JoinCurrent) }
    var lateJoinPolicy by lateJoinPolicyState
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val focus = remember { mutableStateOf<ClubCreateField?>(null) }
    val nameError = errorMessage?.takeIf { name.trim().isEmpty() }?.let { copy.text("enterName") }

    fun save() {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) { errorMessage = copy.text("enterName"); focus.value = ClubCreateField.Name; return }
        if (isSaving) return
        isSaving = true; errorMessage = null
        scope.launch {
            try {
                val summary = store.createClub(trimmedName, description.trim().ifEmpty { null }, avatarPreset,
                    readingMode, sharedReadingDurationDays.takeIf { readingMode == ClubReadingMode.SharedReading },
                    lateJoinPolicy.takeIf { readingMode == ClubReadingMode.SharedReading }, allowsReadingImport)
                if (summary == null) errorMessage = copy.text("clubCreateFailed")
                else if (onCreated != null) onCreated(summary.id) else dismiss()
            } catch (error: CancellationException) { throw error
            } catch (error: Throwable) {
                val code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue
                errorMessage = if (code == "USER_CLUB_LIMIT_REACHED" && accountLimits != null) copy.clubLimitSheetBody(accountLimits.maxOpenOwnedClubs, accountLimits.maxTotalMemberships) else clubCreateErrorMessage(error, copy)
            } finally { isSaving = false }
        }
    }

    BookclubDetailScaffold(copy.text("clubCreateTitle"), copy.text("backAction"), dismiss) {
        BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None) {
            ClubCreateHeader(copy)
            ClubAvatarPicker(copy, name, "", avatarPresetState)
            ClubCreateFields(copy, nameState, descriptionState, nameError, focus)
            ClubCreateRulesSection(copy, readingModeState, sharedReadingDurationDaysState,
                lateJoinPolicyState, allowsReadingImportState, { isShowingRulesInfo = true })
            errorMessage?.let { BookclubNotice(it, true) }
            BookclubButton(copy.text("clubCreateSubmit"), ::save,
                modifier = Modifier.testTag("club.create.submit"), size = BookclubButtonSize.Large,
                enabled = !isSaving, isLoading = isSaving)
        }
    }
    if (isShowingRulesInfo) {
        ModalBottomSheet(onDismissRequest = { isShowingRulesInfo = false }) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

            CompositionLocalProvider(LocalDismiss provides { isShowingRulesInfo = false }) { ClubRulesInfoSheet(copy) }
        }
    }
}
