package com.bookclub.app.feature.clubs.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.feature.clubs.create.ClubImagePicker
import com.bookclub.app.feature.clubs.create.ClubRulePicker
import com.bookclub.app.feature.clubs.create.ClubRuleVisibility
import com.bookclub.app.feature.clubs.models.displayName
import com.bookclub.app.feature.clubs.overview.CancelSheet
import com.bookclub.app.feature.clubs.overview.ClubMutationNotice
import com.bookclub.app.feature.clubs.overview.ClubSheetColumn
import com.bookclub.app.feature.clubs.detail.models.clubCapabilities
import com.bookclub.app.feature.sharedreading.SharedReadingDurationControl
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubField
import com.bookclub.app.ui.components.BookclubIconButton
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubIconSize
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
            if (club.state != "open") {
                BookclubNotice(
                    copy.text(if (club.state == "closed") "clubClosedNotice" else "clubUnknownStateNotice", language),
                    false,
                )
            }
            ClubImagePicker(
                name.ifBlank { club.displayName(copy, language) },
                imageReference,
                state.product.clubs.imageErrors[clubId],
                copy,
                language,
                onPick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                onRemove = { actions.removeClubSettingsImage(clubId) },
            )
            BookclubField(
                label = copy.text("clubSettingsNameLabel", language),
                placeholder = if (club.isRestricted && !nameWasEdited) {
                    copy.text("clubRestrictedFallback", language)
                } else copy.text("clubNamePlaceholder", language),
                value = name,
                modifier = Modifier.testTag("club.settings.name"),
                onValueChange = {
                    actions.updateClubSettingsDraft(
                        draft.copy(name = it, nameWasEdited = true),
                    )
                },
            )
            BookclubField(
                label = copy.text("clubSettingsDescriptionLabel", language),
                placeholder = if (club.isRestricted && !descriptionWasEdited) {
                    copy.text("clubRestrictedNotice", language)
                } else copy.text("clubSettingsDescriptionPlaceholder", language),
                value = description,
                onValueChange = {
                    actions.updateClubSettingsDraft(
                        draft.copy(description = it, descriptionWasEdited = true),
                    )
                },
                minLines = 4,
                maxLines = 6,
            )
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.sectionContent)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        copy.text("clubRulesTitle", language),
                        modifier = Modifier.weight(1f),
                        style = BookclubThemeValues.type.headlineSmall,
                        color = BookclubThemeValues.colors.onSurface,
                    )
                    BookclubIconButton(
                        icon = Icons.Outlined.Info,
                        contentDescription = copy.text("clubRulesInfoTitle", language),
                        onClick = { actions.showSheet(ProductSheet.ClubRulesInfo) },
                        tint = BookclubThemeValues.colors.primary,
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.relatedSiblings)) {
                    ClubRulePicker(
                        copy.text("sharedReadingModeLabel", language),
                        listOf(
                            "free_choice" to copy.text("sharedReadingModeFree", language),
                            "shared_reading" to copy.text("sharedReadingModeShared", language),
                        ),
                        readingMode,
                    ) {
                        actions.updateClubSettingsDraft(draft.copy(readingMode = it))
                    }
                    ClubRuleVisibility(visible = readingMode == "shared_reading") {
                        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.relatedSiblings)) {
                            SharedReadingDurationControl(
                                value = durationDays,
                                copy = copy,
                                language = language,
                                onValueChange = {
                                    actions.updateClubSettingsDraft(
                                        draft.copy(sharedReadingDurationDays = it),
                                    )
                                },
                            )
                            ClubRulePicker(
                                copy.text("sharedReadingLateJoinLabel", language),
                                listOf(
                                    "wait_for_next" to copy.text("sharedReadingLateJoinNext", language),
                                    "join_current" to copy.text("sharedReadingLateJoinCurrent", language),
                                ),
                                lateJoinPolicy,
                            ) {
                                actions.updateClubSettingsDraft(draft.copy(lateJoinPolicy = it))
                            }
                        }
                    }
                    ClubRulePicker(
                        copy.text("clubRuleImportLabel", language),
                        listOf(
                            "yes" to copy.text("clubRuleImportAllowed", language),
                            "no" to copy.text("clubRuleImportNotAllowed", language),
                        ),
                        if (allowsReadingImport) "yes" else "no",
                    ) {
                        actions.updateClubSettingsDraft(
                            draft.copy(allowsReadingImport = it == "yes"),
                        )
                    }
                }
            }
            if (capabilities.canManageInvitations) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = BookclubSpace.minimumTouchTarget)
                        .testTag("club.settings.invitations")
                        .clickable(role = Role.Button) {
                            actions.dismissSheetKeepingSettingsDraft()
                            actions.openDetail(AppRoute.ClubInvitations(club.id))
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                ) {
                    Icon(
                        Icons.Outlined.Email,
                        contentDescription = null,
                        tint = BookclubThemeValues.colors.primary,
                        modifier = Modifier.size(BookclubIconSize.medium),
                    )
                    Text(
                        copy.text("clubInvitationsAction", language),
                        modifier = Modifier.weight(1f),
                        style = BookclubThemeValues.type.headlineSmall,
                        color = BookclubThemeValues.colors.onSurface,
                    )
                    Icon(
                        Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = BookclubThemeValues.colors.onSurfaceVariant,
                        modifier = Modifier.size(BookclubIconSize.small),
                    )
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
                BookclubButton(
                    copy.text("clubDeleteAction", language),
                    onClick = { actions.showSheet(ProductSheet.ClubDelete(clubId)) },
                    variant = BookclubButtonVariant.Danger,
                    size = BookclubButtonSize.Medium,
                )
            }
        }
        CancelSheet(language, copy, actions)
    }
}
