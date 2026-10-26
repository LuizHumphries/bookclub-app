package com.bookclub.app.feature.clubs.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.core.copy.localizedAPIErrorMessage
import com.bookclub.app.core.network.NullableUpdate
import com.bookclub.app.feature.clubs.detail.models.*
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.services.*
import com.bookclub.app.feature.clubs.services.contract.ClubReadingMode
import com.bookclub.app.feature.clubs.invitations.ClubInvitationsView
import com.bookclub.app.feature.clubs.settings.components.*
import com.bookclub.app.ui.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private data class InvitationDestination(val clubID: String, val service: ClubService, val onUpdated: (APIClub) -> Unit)
private fun <T> settingsBinding(read: () -> T, write: (T) -> Unit): MutableState<T> = object : MutableState<T> {
    override var value: T get() = read(); set(value) = write(value)
    override fun component1(): T = value
    override fun component2(): (T) -> Unit = write
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClubSettingsView(club: APIClub, service: ClubService, onSaved: (APIClub) -> Unit,
    onInvitationsClubUpdated: (APIClub) -> Unit, onDeleted: () -> Unit) {
    val copy = LocalProductCopy.current.bookclubCopy(LocalAppSettings.current.language)
    val dismiss = LocalDismiss.current
    var avatarPreset by remember { mutableStateOf(club.avatarPreset.takeUnless { club.isRestricted }) }
    var avatarPresetChanged by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf(if (club.isRestricted) "" else club.name) }
    var nameWasEdited by remember { mutableStateOf(false) }
    var description by remember { mutableStateOf(if (club.isRestricted) "" else club.description.orEmpty()) }
    var descriptionWasEdited by remember { mutableStateOf(false) }
    val allowsReadingImport = remember { mutableStateOf(club.allowsReadingImport ?: true) }
    val readingMode = remember { mutableStateOf(ClubReadingMode.entries.firstOrNull { it.rawValue == club.readingMode } ?: ClubReadingMode.FreeChoice) }
    val sharedReadingDurationDays = remember { mutableStateOf(club.sharedReadingDurationDays ?: 30) }
    val lateJoinPolicy = remember { mutableStateOf(ClubLateJoinPolicy.entries.firstOrNull { it.rawValue == club.lateJoinPolicy } ?: ClubLateJoinPolicy.WaitForNext) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val isShowingDelete = remember { mutableStateOf(false) }
    val isShowingRulesInfo = remember { mutableStateOf(false) }
    val focusedField = remember { mutableStateOf<ClubSettingsField?>(null) }
    var invitationDestination by remember { mutableStateOf<InvitationDestination?>(null) }
    val capabilities = ClubDetailSurfaceCapabilities.resolve(club)
    val avatarBinding = settingsBinding({ avatarPreset }) { avatarPresetChanged = true; avatarPreset = it }
    val nameBinding = settingsBinding({ name }) { nameWasEdited = true; name = it }
    val descriptionBinding = settingsBinding({ description }) { descriptionWasEdited = true; description = it }
    LaunchedEffect(club.isRestricted) {
        if (club.isRestricted) { avatarPreset = null; avatarPresetChanged = false; name = ""; nameWasEdited = false; description = ""; descriptionWasEdited = false }
    }
    fun save() {
        if (!capabilities.canEditSettings) { errorMessage = copy.text(if (club.state == ClubState.Closed) "clubClosedNotice" else "clubUnknownStateNotice"); return }
        val trimmedName = name.trim()
        if ((!club.isRestricted || nameWasEdited) && trimmedName.isEmpty()) { errorMessage = copy.text("enterName"); return }
        if (isSaving) return
        isSaving = true; errorMessage = null
        service.scope.launch {
            try {
                val updated = service.updateClub(club.id, trimmedName.takeIf { nameWasEdited || !club.isRestricted },
                    if (descriptionWasEdited || !club.isRestricted) NullableUpdate.Value(description.trim().ifEmpty { null }) else NullableUpdate.Omit,
                    if (avatarPresetChanged) NullableUpdate.Value(avatarPreset) else NullableUpdate.Omit,
                    allowsReadingImport.value, readingMode.value,
                    sharedReadingDurationDays.value.takeIf { readingMode.value == ClubReadingMode.SharedReading },
                    lateJoinPolicy.value.takeIf { readingMode.value == ClubReadingMode.SharedReading })
                onSaved(updated); dismiss()
            } catch (error: CancellationException) { throw error
            } catch (error: Throwable) { errorMessage = localizedAPIErrorMessage(error, copy, copy.text("clubSettingsFailed"))
            } finally { isSaving = false }
        }
    }
    val destination = invitationDestination
    if (destination != null) {
        BackHandler { invitationDestination = null }
        CompositionLocalProvider(LocalDismiss provides { invitationDestination = null }) {
            ClubInvitationsView(destination.clubID, destination.service, destination.onUpdated)
        }
        return
    }
    ClubSettingsSheets(club, service, copy, capabilities.canDeleteClub && !isSaving, isShowingDelete, isShowingRulesInfo, onDeleted) {
        CompositionLocalProvider(LocalClubSettingsInvitations provides { id, destinationService, onUpdated -> invitationDestination = InvitationDestination(id, destinationService, onUpdated) }) {
            Scaffold(topBar = { CenterAlignedTopAppBar(title = { Text(copy.text("clubSettingsTitle"), style = BookclubThemeValues.type.labelBold) }, actions = { ClubSettingsToolbar(copy, dismiss) }) }) { insets ->
                Box(Modifier.padding(insets)) {
                    BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None, topPadding = BookclubSpace.s2) {
                        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
                            ClubSettingsNotices(club, copy)
                            ClubSettingsFields(copy, club.isRestricted, club.id, avatarBinding, nameBinding, descriptionBinding, nameWasEdited, descriptionWasEdited,
                                errorMessage?.takeIf { name.trim().isEmpty() }?.let { copy.text("enterName") }, focusedField)
                            ClubSettingsRulesSection(copy, readingMode, sharedReadingDurationDays, lateJoinPolicy, allowsReadingImport) { isShowingRulesInfo.value = true }
                            if (capabilities.canManageInvitations) ClubSettingsInvitationsLink(club.id, service, copy, onInvitationsClubUpdated)
                            errorMessage?.let { BookclubNotice(it, true) }
                            BookclubButton(copy.text("clubSettingsSave"), ::save, size = BookclubButtonSize.Large, isLoading = isSaving, enabled = !isSaving && capabilities.canEditSettings)
                            if (capabilities.canDeleteClub) ClubSettingsDeleteAction(copy, capabilities.canDeleteClub && !isSaving) { isShowingDelete.value = true }
                        }
                    }
                }
            }
        }
    }
}
