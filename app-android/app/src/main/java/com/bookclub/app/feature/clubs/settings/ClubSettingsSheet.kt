package com.bookclub.app.feature.clubs.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.feature.clubs.models.displayName
import com.bookclub.app.feature.clubs.sheets.CancelSheet
import com.bookclub.app.feature.clubs.sheets.ClubMutationNotice
import com.bookclub.app.feature.clubs.sheets.ClubSheetColumn
import com.bookclub.app.feature.clubs.detail.models.clubCapabilities
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun isClubSettingsSaveEnabled(
    canSettings: Boolean,
    isRestricted: Boolean,
    nameWasEdited: Boolean,
    name: String,
): Boolean = canSettings &&
    ((isRestricted && !nameWasEdited) || name.trim().isNotEmpty())

@Composable
internal fun ClubSettingsSheet(
    clubId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[clubId] ?: return
    val club = snapshot.club
    val capabilities = clubCapabilities(snapshot)
    val draft = state.product.clubs.settingsDraft?.takeIf { it.clubId == clubId } ?: return
    val name = draft.name
    val nameWasEdited = draft.nameWasEdited
    val description = draft.description
    val descriptionWasEdited = draft.descriptionWasEdited
    val allowsReadingImport = draft.allowsReadingImport
    val readingMode = draft.readingMode
    val durationDays = draft.sharedReadingDurationDays
    val lateJoinPolicy = draft.lateJoinPolicy
    val staged = state.product.clubs.settingsImageReferences
    val imageWasEdited = staged.containsKey(clubId)
    val imageReference = if (imageWasEdited) staged[clubId] else club.visibleImage
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val bytes = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
            bytes?.let { actions.selectClubSettingsImage(clubId, it) }
        }
    }
    ClubSheetColumn {
        Text(copy.text("clubSettingsTitle", language), style = BookclubThemeValues.type.headlineMedium)
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
            ClubSettingsNotices(club, copy, language)
            ClubSettingsFields(
                copy = copy,
                language = language,
                isRestricted = club.isRestricted,
                clubName = club.displayName(copy, language),
                imageReference = imageReference,
                imageError = state.product.clubs.imageErrors[clubId],
                name = name,
                description = description,
                nameWasEdited = nameWasEdited,
                descriptionWasEdited = descriptionWasEdited,
                onPickImage = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                onRemoveImage = { actions.removeClubSettingsImage(clubId) },
                onNameChange = { actions.updateClubSettingsDraft(draft.copy(name = it, nameWasEdited = true)) },
                onDescriptionChange = {
                    actions.updateClubSettingsDraft(draft.copy(description = it, descriptionWasEdited = true))
                },
            )
            ClubSettingsRulesSection(
                copy = copy,
                language = language,
                readingMode = readingMode,
                sharedReadingDurationDays = durationDays,
                lateJoinPolicy = lateJoinPolicy,
                allowsReadingImport = allowsReadingImport,
                onReadingModeChange = { actions.updateClubSettingsDraft(draft.copy(readingMode = it)) },
                onDurationChange = { actions.updateClubSettingsDraft(draft.copy(sharedReadingDurationDays = it)) },
                onLateJoinPolicyChange = { actions.updateClubSettingsDraft(draft.copy(lateJoinPolicy = it)) },
                onAllowsReadingImportChange = {
                    actions.updateClubSettingsDraft(draft.copy(allowsReadingImport = it))
                },
                onShowInfo = { actions.showSheet(ProductSheet.ClubRulesInfo) },
            )
            if (capabilities.canManageInvitations) {
                ClubSettingsInvitationsLink(copy, language) {
                    actions.dismissSheetKeepingSettingsDraft()
                    actions.openDetail(AppRoute.ClubInvitations(club.id))
                }
            }
            ClubMutationNotice(state, copy)
            BookclubButton(
                copy.text("clubSettingsSave", language),
                onClick = {
                    actions.updateClubSettings(
                        clubId,
                        name.trim().takeIf { !club.isRestricted || nameWasEdited },
                        description.trim().ifBlank { null },
                        imageReference,
                        allowsReadingImport,
                        readingMode,
                        durationDays,
                        lateJoinPolicy,
                        !club.isRestricted || nameWasEdited,
                        !club.isRestricted || descriptionWasEdited,
                        imageWasEdited,
                    )
                },
                enabled = isClubSettingsSaveEnabled(
                    canSettings = capabilities.canSettings,
                    isRestricted = club.isRestricted,
                    nameWasEdited = nameWasEdited,
                    name = name,
                ),
                isLoading = state.product.clubs.isMutating,
            )
            if (capabilities.canDelete) {
                ClubSettingsDeleteAction(copy, language) { actions.showSheet(ProductSheet.ClubDelete(clubId)) }
            }
        }
        CancelSheet(language, copy, actions)
    }
}
