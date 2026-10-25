package com.bookclub.app.feature.clubs.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.feature.clubs.create.ClubAvatarPicker
import com.bookclub.app.feature.clubs.models.displayName
import com.bookclub.app.feature.clubs.sheets.CancelSheet
import com.bookclub.app.feature.clubs.sheets.ClubMutationNotice
import com.bookclub.app.feature.clubs.sheets.ClubSheetColumn
import com.bookclub.app.feature.clubs.detail.models.clubCapabilities
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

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
    val avatarPreset = draft.avatarPreset.takeUnless { club.isRestricted }
    val avatarPresetWasEdited = draft.avatarPresetWasEdited
    ClubSheetColumn {
        Text(copy.text("clubSettingsTitle", language), style = BookclubThemeValues.type.headlineMedium)
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
            ClubSettingsNotices(club, copy, language)
            if (capabilities.canSettings) {
                ClubAvatarPicker(
                    clubName = club.displayName(copy, language),
                    clubId = if (club.isRestricted) "" else club.id,
                    preset = avatarPreset,
                    copy = copy,
                    language = language,
                    onSelect = {
                        actions.updateClubSettingsDraft(draft.copy(avatarPreset = it, avatarPresetWasEdited = true))
                    },
                    isDisabled = state.product.clubs.isMutating,
                )
            }
            ClubSettingsFields(
                copy = copy,
                language = language,
                isRestricted = club.isRestricted,
                clubName = club.displayName(copy, language),
                name = name,
                description = description,
                nameWasEdited = nameWasEdited,
                descriptionWasEdited = descriptionWasEdited,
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
                        avatarPreset,
                        allowsReadingImport,
                        readingMode,
                        durationDays,
                        lateJoinPolicy,
                        !club.isRestricted || nameWasEdited,
                        !club.isRestricted || descriptionWasEdited,
                        avatarPresetWasEdited,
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
