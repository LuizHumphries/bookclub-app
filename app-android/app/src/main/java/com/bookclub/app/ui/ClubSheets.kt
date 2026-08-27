package com.bookclub.app.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowCircleDown
import androidx.compose.material.icons.outlined.ArrowCircleUp
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.ClubBookMutation
import com.bookclub.app.core.product.ClubMembership
import com.bookclub.app.core.product.ClubSnapshot
import com.bookclub.app.core.product.MembershipMutation
import com.bookclub.app.core.product.ReadingStatus
import com.bookclub.app.core.product.SearchBook
import com.bookclub.app.ui.components.BookclubAvatar
import com.bookclub.app.ui.components.BookclubBadge
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubChip
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.components.BookclubField
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubSearchField
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ClubSheet(
    sheet: ProductSheet,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    when (sheet) {
        ProductSheet.EnterClub -> ClubSheetColumn {
            EnterClubContent(state.product.clubs.invitationIsInbound, state, copy, actions)
            CancelSheet(
                state.language,
                copy,
                actions,
                enabled = !state.product.clubs.isAcceptingInvitation,
            )
        }
        ProductSheet.ClubRulesInfo -> ClubRulesInfoSheet(state.language, copy, actions)
        is ProductSheet.ClubReadingSetup -> ClubReadingSetupSheet(sheet, state, copy, actions)
        is ProductSheet.ClubSettings -> ClubSettingsSheet(sheet.clubId, state, copy, actions)
        is ProductSheet.ClubDelete -> ClubDeleteSheet(sheet.clubId, state, copy, actions)
        is ProductSheet.ClubBookPicker -> ClubBookPickerSheet(sheet.clubId, state, copy, actions)
        is ProductSheet.ClubInvite -> ClubInviteSheet(sheet.clubId, state, copy, actions)
        is ProductSheet.ClubMemberActions -> ClubMemberActionsSheet(sheet, state, copy, actions)
        is ProductSheet.ClubMemberConfirm -> ClubMemberConfirmSheet(sheet, state, copy, actions)
        is ProductSheet.ClubLifecycle -> ClubLifecycleSheet(sheet, state, copy, actions)
        is ProductSheet.ClubLeave -> ClubLeaveSheet(sheet.clubId, state, copy, actions)
        is ProductSheet.ClubBookManagement -> ClubBookManagementSheet(sheet, state, copy, actions)
        is ProductSheet.ClubReadingWithdrawal -> ClubReadingWithdrawalSheet(sheet, state, copy, actions)
        is ProductSheet.InvitationRevoke -> InvitationRevokeSheet(sheet, state, copy, actions)
        is ProductSheet.TransferConfirmation -> TransferConfirmationSheet(sheet, state, copy, actions)
        else -> Unit
    }
}

@Composable
private fun ClubRulesInfoSheet(language: ProductLanguage, copy: ProductCopy, actions: BookclubActions) {
    ClubSheetColumn {
        BookclubCard(contentPadding = BookclubSpace.cardPaddingLg) {
            Text(copy.text("clubRulesInfoTitle", language), style = BookclubThemeValues.type.headlineMedium)
            Text(
                copy.text("clubRulesInfoIntro", language),
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        }
        RulesBlock(
            Icons.Outlined.FileDownload,
            copy.text("clubRuleImportInfoTitle", language),
            copy.text("clubRuleImportInfoBody", language),
            listOf(
                copy.text("clubRuleImportForbiddenInfo", language),
                copy.text("clubRuleImportAfterImportInfo", language),
                copy.text("clubRuleImportFullRecordInfo", language),
            ),
        )
        RulesBlock(
            Icons.Outlined.AutoAwesome,
            copy.text("clubRulePointsInfoTitle", language),
            copy.text("clubRulePointsInfoBody", language),
            listOf(
                copy.text("clubRulePointsEligibleInfo", language),
                copy.text("clubRulePointsNotEligibleInfo", language),
            ),
        )
        CancelSheet(language, copy, actions)
    }
}

@Composable
private fun RulesBlock(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
    facts: List<String>,
) {
    BookclubCard(
        contentPadding = BookclubSpace.cardPaddingLg,
        contentSpacing = BookclubSpace.stackMd,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(BookclubSpace.minimumTouchTarget)
                    .background(
                        BookclubThemeValues.colors.primary.copy(alpha = 0.10f),
                        RoundedCornerShape(BookclubRadius.small),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = BookclubThemeValues.colors.primary)
            }
            Text(title, style = BookclubThemeValues.type.headlineSmall)
        }
        Text(body, style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            facts.forEach { fact ->
                Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm), verticalAlignment = Alignment.Top) {
                    Icon(
                        Icons.Outlined.Check,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp).padding(top = 3.dp),
                        tint = BookclubThemeValues.colors.primary,
                    )
                    Text(fact, modifier = Modifier.weight(1f), style = BookclubThemeValues.type.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun ClubReadingSetupSheet(
    sheet: ProductSheet.ClubReadingSetup,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[sheet.clubId]
    val book = snapshot?.books?.firstOrNull { it.id == sheet.clubBookId }
    val local = book?.let { target -> state.product.library.entries.firstOrNull {
        it.book.id == target.book.id ||
            (!target.book.externalId.isNullOrBlank() && target.book.externalId == it.book.externalId)
    } }
    val openRecord = local?.currentRecord?.takeIf {
        it.readingStatus == ReadingStatus.Reading || it.readingStatus == ReadingStatus.Paused
    }
    val canStart = snapshot?.let(::clubCapabilities)?.canStartReading == true
    ClubSheetColumn {
        Text(copy.text("clubReadingSetupTitle", language), style = BookclubThemeValues.type.headlineMedium)
        if (!canStart) BookclubNotice(copy.text("clubClosedNotice", language), false)
        if (book != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.Top) {
                BookclubCover(book.book.title, book.book.normalizedCoverUrl, width = 136.dp)
                Column(Modifier.weight(1f)) {
                    Text(book.book.title, style = BookclubThemeValues.type.headlineMedium)
                    Text(
                        book.book.authorLine,
                        style = BookclubThemeValues.type.bodyMedium,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                }
            }
        }
        Text(
            copy.text(if (openRecord == null) "clubReadingSetupFreshSubtitle" else "clubReadingSetupImportSubtitle", language),
            style = BookclubThemeValues.type.bodyLarge,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        ClubMutationNotice(state, copy)
        if (canStart && book != null) {
            BookclubButton(
                copy.text(if (openRecord == null) "clubStartFresh" else "clubUseCurrentReading", language),
                onClick = {
                    actions.createClubReading(
                        sheet.clubId,
                        sheet.clubBookId,
                        if (openRecord == null) "start_new" else "import_existing",
                        openRecord?.id,
                    )
                },
                isLoading = state.product.clubs.isMutating,
            )
        }
        CancelSheet(language, copy, actions)
    }
}

@Composable
private fun ClubSettingsSheet(
    clubId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[clubId] ?: return
    val club = snapshot.club
    val capabilities = clubCapabilities(snapshot)
    var name by remember(club.id) { mutableStateOf(club.name) }
    var description by remember(club.id) { mutableStateOf(club.description.orEmpty()) }
    var importPolicy by remember(club.id) {
        mutableStateOf(club.importCountingPolicy?.takeIf { it in setOf("forbidden", "after_import", "full_record") })
    }
    var pointPolicy by remember(club.id) {
        mutableStateOf(club.importedReadingPointPolicy?.takeIf { it in setOf("eligible", "not_eligible") })
    }
    val staged = state.product.clubs.settingsImageReferences
    val imageReference = if (staged.containsKey(clubId)) staged[clubId] else club.image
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
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackLg)) {
            if (club.state != "open") {
                BookclubNotice(
                    copy.text(if (club.state == "closed") "clubClosedNotice" else "clubUnknownStateNotice", language),
                    false,
                )
            }
            ClubImagePicker(
                name,
                imageReference,
                state.product.clubs.imageErrors[clubId],
                copy,
                language,
                onPick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                onRemove = { actions.removeClubSettingsImage(clubId) },
            )
            BookclubField(copy.text("clubSettingsNameLabel", language), name, { name = it })
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                Text(copy.text("clubSettingsDescriptionLabel", language), style = BookclubThemeValues.type.labelBold)
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(copy.text("clubSettingsDescriptionPlaceholder", language)) },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(BookclubRadius.input),
                )
            }
            BookclubCard(contentSpacing = BookclubSpace.stackMd) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        copy.text("clubRulesTitle", language),
                        modifier = Modifier.weight(1f),
                        style = BookclubThemeValues.type.headlineSmall,
                    )
                    IconButton(onClick = { actions.showSheet(ProductSheet.ClubRulesInfo) }) {
                        Icon(
                            Icons.Outlined.Info,
                            contentDescription = copy.text("clubRulesInfoTitle", language),
                            tint = BookclubThemeValues.colors.primary,
                        )
                    }
                }
                ClubPolicyPicker(
                    copy.text("clubRuleImportLabel", language),
                    listOf(
                        "forbidden" to copy.text("clubRuleImportForbidden", language),
                        "after_import" to copy.text("clubRuleImportAfterImport", language),
                        "full_record" to copy.text("clubRuleImportFullRecord", language),
                    ),
                    importPolicy,
                    showsSelectionLabel = false,
                ) { importPolicy = it }
                ClubPolicyPicker(
                    copy.text("clubRulePointsLabel", language),
                    listOf(
                        "eligible" to copy.text("clubRulePointsEligible", language),
                        "not_eligible" to copy.text("clubRulePointsNotEligible", language),
                    ),
                    pointPolicy,
                    showsSelectionLabel = false,
                ) { pointPolicy = it }
            }
            ClubMutationNotice(state, copy)
            BookclubButton(
                copy.text("clubSettingsSave", language),
                onClick = {
                    actions.updateClubSettings(
                        clubId,
                        name,
                        description.trim().ifBlank { null },
                        imageReference,
                        importPolicy,
                        pointPolicy,
                    )
                },
                enabled = capabilities.canSettings && name.trim().isNotEmpty(),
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

@Composable
private fun ClubDeleteSheet(clubId: String, state: BookclubUiState, copy: ProductCopy, actions: BookclubActions) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[clubId]
    val canDelete = snapshot?.let(::clubCapabilities)?.canDelete == true
    ClubSheetColumn {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            Text(copy.text("clubDeleteTitle", language), style = BookclubThemeValues.type.headlineMedium)
            Text(
                snapshot?.club?.name.orEmpty(),
                style = BookclubThemeValues.type.bodyLarge,
            )
            Text(
                copy.text("clubDeleteBody", language),
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
            if (!canDelete) BookclubNotice(copy.text("clubDeleteUnavailable", language), true)
            ClubMutationNotice(state, copy)
            BookclubButton(
                copy.text("clubDeleteAction", language),
                onClick = { actions.deleteClub(clubId) },
                variant = BookclubButtonVariant.Danger,
                enabled = canDelete,
                isLoading = state.product.clubs.isMutating,
            )
            BookclubButton(
                copy.text("cancelAction", language),
                onClick = actions.dismissSheet,
                variant = BookclubButtonVariant.Text,
                size = BookclubButtonSize.Medium,
            )
        }
    }
}

@Composable
private fun ClubBookPickerSheet(
    clubId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[clubId]
    val canAdd = snapshot?.let(::clubCapabilities)?.canAddBook == true
    val clubs = state.product.clubs
    ClubSheetColumn {
        Text(copy.text("clubAddBookTitle", language), style = BookclubThemeValues.type.headlineLarge)
        if (canAdd) {
            BookclubSearchField(
                placeholder = copy.text("clubBookSearchPlaceholder", language),
                value = clubs.bookPickerTerm,
                onValueChange = actions.updateClubBookSearchTerm,
                clearLabel = copy.text("searchClear", language),
                onSubmit = actions.submitClubBookSearch,
            )
            when {
                clubs.bookPickerError != null -> BookclubNotice(clubs.bookPickerError, true)
                clubs.bookPickerIsSearching -> ClubBookSearchLoading(copy.text("clubLoading", language))
                clubs.bookPickerResults.isEmpty() && !clubs.bookPickerHasSearched -> BookclubEmptyState(
                    title = copy.text("clubBooksTitle", language),
                    body = copy.text("clubBookSearchEmpty", language),
                    icon = Icons.Outlined.AutoStories,
                    accent = BookclubThemeValues.accents.amber,
                )
                clubs.bookPickerResults.isEmpty() -> Text(
                    copy.text("clubBookSearchNoResults", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
                else -> Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
                    clubs.bookPickerResults.forEach { item ->
                        ClubBookSearchRow(item, snapshot, true, state, copy, language, actions, clubId)
                    }
                }
            }
        } else {
            BookclubNotice(copy.text("clubClosedNotice", language), false)
        }
        CancelSheet(language, copy, actions)
    }
}

@Composable
private fun ClubBookSearchRow(
    item: SearchBook,
    snapshot: ClubSnapshot?,
    canAdd: Boolean,
    state: BookclubUiState,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    clubId: String,
) {
    val existing = snapshot?.books?.any {
        it.book.id == item.bookId ||
            (!item.externalId.isNullOrBlank() && item.externalId == it.book.externalId)
    } == true
    val adding = state.product.clubs.bookPickerAddingId == item.id
    BookclubCard {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
            BookclubCover(item.title, item.normalizedCoverUrl, width = 56.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                Text(item.title, style = BookclubThemeValues.type.headlineSmall)
                Text(
                    item.authorLine,
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                    maxLines = 2,
                )
                when {
                    existing -> Row(
                        modifier = Modifier.padding(top = BookclubSpace.s1),
                        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = BookclubThemeValues.colors.primary,
                        )
                        Text(
                            copy.text("clubBookAlreadyAdded", language),
                            style = BookclubThemeValues.type.labelBold,
                            color = BookclubThemeValues.colors.primary,
                        )
                    }
                    adding -> CircularProgressIndicator(
                        Modifier.padding(top = BookclubSpace.s1).size(24.dp),
                        color = BookclubThemeValues.colors.primary,
                    )
                    !item.isAddable -> Text(
                        copy.text("clubBookNotAddable", language),
                        modifier = Modifier.padding(top = BookclubSpace.s1),
                        style = BookclubThemeValues.type.labelSmall,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                    else -> BookclubButton(
                        copy.text("clubAddBookAction", language),
                        onClick = { actions.addClubBook(clubId, item.id) },
                        modifier = Modifier.padding(top = BookclubSpace.s1),
                        variant = BookclubButtonVariant.Tonal,
                        size = BookclubButtonSize.Small,
                        fullWidth = false,
                        enabled = canAdd && state.product.clubs.bookPickerAddingId == null,
                    )
                }
            }
        }
    }
}

@Composable
private fun ClubBookSearchLoading(label: String) {
    Column(
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
    ) {
        repeat(3) {
            Row(
                modifier = Modifier.fillMaxWidth()
                    .background(
                        BookclubThemeValues.colors.surfaceContainerLowest,
                        RoundedCornerShape(BookclubRadius.card),
                    )
                    .padding(BookclubSpace.cardPadding),
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
            ) {
                Box(
                    Modifier.size(width = 56.dp, height = 84.dp)
                        .background(
                            BookclubThemeValues.colors.surfaceContainerHigh,
                            RoundedCornerShape(BookclubRadius.cover),
                        )
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
                ) {
                    Box(
                        Modifier.width(BookclubSpace.s6 * 2).height(BookclubSpace.stackSm)
                            .background(
                                BookclubThemeValues.colors.surfaceContainerHigh,
                                RoundedCornerShape(BookclubRadius.small),
                            )
                    )
                    Box(
                        Modifier.width(BookclubSpace.s6 * 3).height(BookclubSpace.s1)
                            .background(
                                BookclubThemeValues.colors.surfaceContainerHigh,
                                RoundedCornerShape(BookclubRadius.small),
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun ClubInviteSheet(clubId: String, state: BookclubUiState, copy: ProductCopy, actions: BookclubActions) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[clubId]
    val club = snapshot?.club
    val issued = state.product.clubs.issuedInvitations[clubId]
    val canIssue = snapshot?.let(::clubCapabilities)?.canInvite == true
    val context = LocalContext.current
    ClubSheetColumn {
        if (!canIssue) {
            BookclubNotice(copy.text("clubClosedNotice", language), false)
        }
        Text(copy.text("clubInviteTitle", language), style = BookclubThemeValues.type.headlineLarge)
        Text(
            copy.text("clubInviteSubtitle", language),
            style = BookclubThemeValues.type.bodyLarge,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        if (canIssue && issued == null) {
            BookclubCard(
                contentPadding = BookclubSpace.cardPaddingLg,
                contentSpacing = BookclubSpace.stackMd,
            ) {
                Text(copy.text("clubInviteReady", language), style = BookclubThemeValues.type.headlineSmall)
                BookclubButton(
                    copy.text("clubInviteCreate", language),
                    onClick = { actions.issueInvitation(clubId) },
                    size = BookclubButtonSize.Medium,
                    isLoading = state.product.clubs.isMutating,
                )
            }
        } else if (canIssue && issued != null) {
            val shareValue = issued.shareUrl.takeIf(String::isNotBlank) ?: issued.token
            val hasShareUrl = issued.shareUrl.isNotBlank()
            BookclubCard(
                contentPadding = BookclubSpace.cardPaddingLg,
                contentSpacing = BookclubSpace.stackMd,
            ) {
                Text(copy.text("clubInviteReady", language), style = BookclubThemeValues.type.headlineSmall)
                InviteValue(
                    copy.text(if (hasShareUrl) "clubInviteLinkLabel" else "clubInviteTokenLabel", language),
                    shareValue,
                    copy.text(if (hasShareUrl) "clubInviteLinkBody" else "clubInviteTokenBody", language),
                )
                BookclubButton(
                    copy.text("clubInviteShare", language),
                    onClick = {
                        val message = "${copy.text("clubInviteShareMessage", language, parameters = mapOf("clubName" to club?.name.orEmpty()))}\n$shareValue"
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, copy.text("clubInviteShareSubject", language, parameters = mapOf("clubName" to club?.name.orEmpty())))
                            putExtra(Intent.EXTRA_TEXT, message)
                        }
                        context.startActivity(Intent.createChooser(intent, copy.text("clubInviteShare", language)))
                    },
                    size = BookclubButtonSize.Medium,
                    fullWidth = false,
                    leadingIcon = Icons.Outlined.Share,
                )
            }
        }
        ClubMutationNotice(state, copy)
        BookclubButton(
            copy.text("cancelAction", language),
            onClick = actions.dismissSheet,
            variant = BookclubButtonVariant.Text,
            size = BookclubButtonSize.Medium,
            enabled = !state.product.clubs.isMutating,
        )
    }
}

@Composable
private fun InviteValue(title: String, value: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
        Text(title, style = BookclubThemeValues.type.labelBold)
        Text(
            value,
            modifier = Modifier.clearAndSetSemantics { contentDescription = title },
            style = BookclubThemeValues.type.labelSmall,
        )
        Text(body, style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
    }
}

@Composable
private fun ClubMemberActionsSheet(
    sheet: ProductSheet.ClubMemberActions,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[sheet.clubId] ?: return
    val membership = snapshot.memberships.firstOrNull { it.id == sheet.membershipId } ?: return
    val name = membership.user?.name ?: copy.text("clubMemberFallback", language)
    val isClubWritable = clubCapabilities(snapshot).canManageMembers
    val memberActions = listOf("promote", "demote", "unblock", "block").filter {
        isClubWritable && it in membership.availableActions.orEmpty()
    }
    ClubSheetColumn {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            Text(copy.text("clubMemberActions", language), style = BookclubThemeValues.type.headlineMedium)
            Text(
                name,
                style = BookclubThemeValues.type.bodyLarge,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
            if (!isClubWritable) {
                BookclubNotice(copy.text("clubClosedNotice", language), false)
            }
            ClubMutationNotice(state, copy)
            if (memberActions.isNotEmpty()) {
                BookclubCard(contentPadding = BookclubSpace.zero, contentSpacing = BookclubSpace.zero) {
                    memberActions.forEachIndexed { index, action ->
                        ClubMemberActionRow(
                            action = action,
                            language = language,
                            copy = copy,
                            enabled = !state.product.clubs.isMutating,
                        ) {
                            if (action == "block") {
                                actions.showSheet(ProductSheet.ClubMemberConfirm(sheet.clubId, sheet.membershipId, action))
                            } else {
                                val mutation = when (action) {
                                    "promote" -> MembershipMutation.Promote
                                    "demote" -> MembershipMutation.Demote
                                    else -> MembershipMutation.Unblock
                                }
                                actions.changeMembership(sheet.clubId, sheet.membershipId, mutation)
                            }
                        }
                        if (index != memberActions.lastIndex) BookclubDivider()
                    }
                }
            }
            if (isClubWritable && "remove" in membership.availableActions.orEmpty()) {
                BookclubButton(
                    copy.text("clubRemoveMember", language),
                    onClick = {
                        actions.showSheet(ProductSheet.ClubMemberConfirm(sheet.clubId, sheet.membershipId, "remove"))
                    },
                    variant = BookclubButtonVariant.Danger,
                    size = BookclubButtonSize.Medium,
                    fullWidth = false,
                    enabled = !state.product.clubs.isMutating,
                    leadingIcon = Icons.Outlined.PersonRemove,
                )
            }
            BookclubButton(
                copy.text("cancelAction", language),
                onClick = actions.dismissSheet,
                variant = BookclubButtonVariant.Text,
                size = BookclubButtonSize.Small,
                fullWidth = false,
            )
        }
    }
}

@Composable
private fun ClubMemberActionRow(
    action: String,
    language: ProductLanguage,
    copy: ProductCopy,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val titleKey = when (action) {
        "promote" -> "clubPromoteMember"
        "demote" -> "clubDemoteMember"
        "unblock" -> "clubUnblockMember"
        else -> "clubBlockMember"
    }
    val icon = when (action) {
        "promote" -> Icons.Outlined.ArrowCircleUp
        "demote" -> Icons.Outlined.ArrowCircleDown
        "unblock" -> Icons.Outlined.LockOpen
        else -> Icons.Outlined.Block
    }
    val tint = when (action) {
        "promote", "unblock" -> BookclubThemeValues.colors.primary
        "block" -> BookclubThemeValues.colors.error
        else -> BookclubThemeValues.colors.onSurfaceVariant
    }
    Row(
        modifier = Modifier.fillMaxWidth()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = BookclubSpace.controlHeight)
            .padding(horizontal = BookclubSpace.cardPaddingLg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
    ) {
        Box(Modifier.size(BookclubSpace.minimumTouchTarget), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = tint)
        }
        Text(
            copy.text(titleKey, language),
            modifier = Modifier.weight(1f),
            style = BookclubThemeValues.type.bodyMedium,
            color = if (action == "block") BookclubThemeValues.colors.error
            else BookclubThemeValues.colors.onSurface,
        )
        Icon(
            Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = BookclubThemeValues.colors.outline,
        )
    }
}

@Composable
private fun ClubMemberConfirmSheet(
    sheet: ProductSheet.ClubMemberConfirm,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val blocking = sheet.action == "block"
    val membership = state.product.clubs.snapshots[sheet.clubId]
        ?.memberships?.firstOrNull { it.id == sheet.membershipId }
    val memberName = membership?.user?.name ?: copy.text("clubMemberFallback", language)
    ClubSheetColumn {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            Text(
                copy.text(if (blocking) "clubBlockMemberTitle" else "clubRemoveMemberTitle", language),
                style = BookclubThemeValues.type.headlineMedium,
            )
            Text(memberName, style = BookclubThemeValues.type.bodyLarge)
            Text(
                copy.text(if (blocking) "clubBlockMemberBody" else "clubRemoveMemberBody", language),
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
            ClubMutationNotice(state, copy)
            BookclubButton(
                copy.text(if (blocking) "clubBlockMember" else "clubRemoveMember", language),
                onClick = {
                    if (blocking) actions.changeMembership(sheet.clubId, sheet.membershipId, MembershipMutation.Block)
                    else actions.removeMembership(sheet.clubId, sheet.membershipId)
                },
                variant = BookclubButtonVariant.Danger,
                size = BookclubButtonSize.Medium,
                isLoading = state.product.clubs.isMutating,
            )
            BookclubButton(
                copy.text("cancelAction", language),
                onClick = actions.dismissSheet,
                variant = BookclubButtonVariant.Text,
                size = BookclubButtonSize.Small,
                fullWidth = false,
            )
        }
    }
}

@Composable
private fun ClubLifecycleSheet(
    sheet: ProductSheet.ClubLifecycle,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val isReopen = sheet.action == "reopen"
    val isClose = sheet.action == "close"
    if (!isReopen && !isClose) return
    val snapshot = state.product.clubs.snapshots[sheet.clubId]
    val club = snapshot?.club ?: state.product.library.clubs.firstOrNull { it.id == sheet.clubId } ?: return
    val canConfirm = if (isReopen) {
        canReopenClub(club) && (snapshot == null || clubCapabilities(snapshot).canReopen)
    } else {
        snapshot?.let(::clubCapabilities)?.canClose == true
    }
    ClubSheetColumn {
        Text(
            copy.text(
                if (isReopen) "clubReopenTitle" else "clubCloseTitle",
                language,
                parameters = mapOf("name" to club.name),
            ),
            style = BookclubThemeValues.type.headlineMedium,
        )
        Text(
            copy.text(
                if (isReopen) "clubReopenBody" else "clubCloseBody",
                language,
                parameters = mapOf("name" to club.name),
            ),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        ClubMutationNotice(state, copy)
        BookclubButton(
            copy.text(if (isReopen) "clubReopenAction" else "clubCloseAction", language),
            onClick = { actions.closeOrReopenClub(sheet.clubId, isReopen) },
            variant = if (isReopen) BookclubButtonVariant.Solid else BookclubButtonVariant.Danger,
            enabled = canConfirm,
            isLoading = state.product.clubs.isMutating,
            leadingIcon = if (isReopen) Icons.Outlined.LockOpen else null,
        )
        CancelSheet(language, copy, actions, enabled = !state.product.clubs.isMutating)
    }
}

@Composable
private fun ClubLeaveSheet(clubId: String, state: BookclubUiState, copy: ProductCopy, actions: BookclubActions) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[clubId] ?: return
    val canLeave = clubCapabilities(snapshot).canLeave && snapshot.club.viewerMembership?.role != "owner"
    ClubSheetColumn {
        Text(
            copy.text("clubLeaveTitle", language, parameters = mapOf("name" to snapshot.club.name)),
            style = BookclubThemeValues.type.headlineMedium,
        )
        Text(
            copy.text("clubLeaveBody", language, parameters = mapOf("name" to snapshot.club.name)),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
            (1..5).forEach { variant ->
                Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = BookclubThemeValues.colors.primary)
                    Text(
                        copy.text(
                            "clubLeaveFacts",
                            language,
                            variant = variant,
                            parameters = mapOf("name" to snapshot.club.name),
                        ),
                        modifier = Modifier.weight(1f),
                        style = BookclubThemeValues.type.bodyMedium,
                    )
                }
            }
        }
        ClubMutationNotice(state, copy)
        BookclubButton(
            copy.text("clubLeaveAction", language),
            onClick = { actions.leaveClub(clubId) },
            variant = BookclubButtonVariant.Danger,
            enabled = canLeave,
            isLoading = state.product.clubs.isMutating,
        )
        CancelSheet(language, copy, actions, enabled = !state.product.clubs.isMutating)
    }
}

@Composable
private fun ClubBookManagementSheet(
    sheet: ProductSheet.ClubBookManagement,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[sheet.clubId] ?: return
    val book = snapshot.books.firstOrNull { it.id == sheet.clubBookId } ?: return
    val variant = when (sheet.intent) { "archive" -> 1; "delete" -> 2; "unarchive" -> 3; else -> 4 }
    val isInUse = state.product.clubs.mutationErrorCode == "CLUB_BOOK_IN_USE"
    ClubSheetColumn {
        Text(
            if (isInUse) {
                copy.text("clubBookInUseTitle", language, parameters = mapOf("bookTitle" to book.book.title))
            } else copy.text(
                    "clubBookManagementTitle",
                    language,
                    variant = variant,
                    parameters = mapOf("bookTitle" to book.book.title, "clubName" to snapshot.club.name),
                ),
            style = BookclubThemeValues.type.headlineMedium,
        )
        Text(
            if (isInUse) copy.text("clubBookInUseBody", language) else copy.text(
                "clubBookManagementBody",
                language,
                variant = variant,
                parameters = mapOf("bookTitle" to book.book.title, "clubName" to snapshot.club.name),
            ),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        if (sheet.intent == "archive") {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                (1..2).forEach { fact ->
                    Text(
                        copy.text("clubBookManagementFacts", language, variant = fact, parameters = mapOf("clubName" to snapshot.club.name)),
                        style = BookclubThemeValues.type.bodyMedium,
                    )
                }
            }
        } else if (sheet.intent == "delete") {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                (3..4).forEach { fact ->
                    Text(
                        copy.text("clubBookManagementFacts", language, variant = fact, parameters = mapOf("clubName" to snapshot.club.name)),
                        style = BookclubThemeValues.type.bodyMedium,
                    )
                }
            }
        }
        snapshot.bookPolicy?.let { policy ->
            if (policy.availableClubBooks != null && policy.maxAvailableClubBooks != null) {
                Text(
                    copy.text(
                        "clubBookCapacity",
                        language,
                        parameters = mapOf(
                            "available" to policy.availableClubBooks.toString(),
                            "maximum" to policy.maxAvailableClubBooks.toString(),
                        ),
                    ),
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
        }
        if (!isInUse) ClubMutationNotice(state, copy)
        if (isInUse) {
            BookclubButton(
                copy.text("clubBookArchiveAlternative", language),
                onClick = {
                    actions.showSheet(ProductSheet.ClubBookManagement(sheet.clubId, sheet.clubBookId, "archive"))
                },
            )
        } else {
            BookclubButton(
                copy.text(
                    when (sheet.intent) {
                        "archive" -> "clubBookArchiveConfirm"
                        "delete" -> "clubBookDeleteConfirm"
                        else -> "clubBookUnarchiveAction"
                    },
                    language,
                ),
                onClick = {
                    when (sheet.intent) {
                        "archive" -> actions.mutateClubBook(sheet.clubId, sheet.clubBookId, ClubBookMutation.Archive)
                        "unarchive" -> actions.mutateClubBook(sheet.clubId, sheet.clubBookId, ClubBookMutation.Unarchive)
                        "delete" -> actions.deleteClubBook(sheet.clubId, sheet.clubBookId)
                    }
                },
                variant = if (sheet.intent == "delete") BookclubButtonVariant.Danger else BookclubButtonVariant.Solid,
                isLoading = state.product.clubs.isMutating,
            )
        }
        CancelSheet(language, copy, actions, enabled = !state.product.clubs.isMutating)
    }
}

@Composable
private fun ClubReadingWithdrawalSheet(
    sheet: ProductSheet.ClubReadingWithdrawal,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[sheet.clubId] ?: return
    val reading = snapshot.readings.firstOrNull { it.id == sheet.readingId } ?: return
    val book = snapshot.books.firstOrNull { it.id == reading.clubBookId } ?: return
    ClubSheetColumn {
        Text(
            copy.text(
                "clubRemoveReadingTitle",
                language,
                parameters = mapOf("bookTitle" to book.book.title, "clubName" to snapshot.club.name),
            ),
            style = BookclubThemeValues.type.headlineMedium,
        )
        Text(
            copy.text(
                "clubRemoveReadingBody",
                language,
                parameters = mapOf("bookTitle" to book.book.title, "clubName" to snapshot.club.name),
            ),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            (1..2).forEach { variant ->
                Text(
                    copy.text(
                        "clubRemoveReadingFacts",
                        language,
                        variant = variant,
                        parameters = mapOf("bookTitle" to book.book.title, "clubName" to snapshot.club.name),
                    ),
                    style = BookclubThemeValues.type.bodyMedium,
                )
            }
        }
        ClubMutationNotice(state, copy)
        BookclubButton(
            copy.text("clubRemoveReadingConfirm", language),
            onClick = { actions.withdrawClubReading(sheet.clubId, sheet.readingId) },
            variant = BookclubButtonVariant.Danger,
            isLoading = state.product.clubs.isMutating,
        )
        CancelSheet(language, copy, actions, enabled = !state.product.clubs.isMutating)
    }
}

@Composable
private fun InvitationRevokeSheet(
    sheet: ProductSheet.InvitationRevoke,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val invitation = state.product.clubs.invitationRows[sheet.clubId]
        ?.firstOrNull { it.id == sheet.invitationId } ?: return
    ClubSheetColumn {
        Text(
            copy.text(
                "clubInvitationRevokeTitle",
                language,
                parameters = mapOf("createdDate" to localizedDate(invitation.createdAt, language, copy)),
            ),
            style = BookclubThemeValues.type.headlineMedium,
        )
        Text(
            copy.text("clubInvitationRevokeBody", language),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        ClubMutationNotice(state, copy)
        BookclubButton(
            copy.text("clubInvitationRevokeConfirm", language),
            onClick = { actions.revokeInvitation(sheet.clubId, sheet.invitationId) },
            variant = BookclubButtonVariant.Danger,
            enabled = invitation.isOpen,
            isLoading = state.product.clubs.isMutating,
        )
        CancelSheet(language, copy, actions, enabled = !state.product.clubs.isMutating)
    }
}

@Composable
private fun TransferConfirmationSheet(
    sheet: ProductSheet.TransferConfirmation,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[sheet.clubId] ?: return
    val candidate = snapshot.memberships.firstOrNull { it.id == sheet.candidateMembershipId } ?: return
    val name = candidate.user?.name ?: copy.text("clubMemberFallback", language)
    val preview = state.product.clubs.transferPreviews[sheet.clubId]
    ClubSheetColumn {
        Text(
            copy.text(
                "clubTransferConfirmationTitle",
                language,
                parameters = mapOf("candidateName" to name, "clubName" to snapshot.club.name),
            ),
            style = BookclubThemeValues.type.headlineLarge,
        )
        BookclubCard(contentPadding = BookclubSpace.cardPaddingLg) {
            (1..4).forEach { variant ->
                Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Outlined.Check, contentDescription = null, tint = BookclubThemeValues.colors.primary)
                    Text(
                        copy.text(
                            "clubTransferConfirmationConsequences",
                            language,
                            variant = variant,
                            parameters = mapOf("candidateName" to name, "clubName" to snapshot.club.name),
                        ),
                        modifier = Modifier.weight(1f),
                        style = BookclubThemeValues.type.bodyMedium,
                    )
                }
            }
            preview?.policy?.let { policy ->
                Text(
                    copy.text(
                        "clubTransferPolicy",
                        language,
                        parameters = mapOf(
                            "current" to policy.openOwnedClubs.toString(),
                            "after" to policy.openOwnedClubsAfterTransfer.toString(),
                            "max" to policy.maxOpenOwnedClubs.toString(),
                        ),
                    ),
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
        }
        ClubMutationNotice(state, copy)
        BookclubButton(
            copy.text("clubTransferConfirm", language),
            onClick = { actions.transferOwnership(sheet.clubId, sheet.candidateMembershipId) },
            variant = BookclubButtonVariant.Danger,
            enabled = preview?.eligible == true,
            isLoading = state.product.clubs.isMutating,
        )
        CancelSheet(language, copy, actions, enabled = !state.product.clubs.isMutating)
    }
}

@Composable
private fun ClubMutationNotice(state: BookclubUiState, copy: ProductCopy) {
    state.product.clubs.mutationMessage?.let { BookclubNotice(it, state.product.clubs.mutationFailed) }
}

@Composable
private fun CancelSheet(
    language: ProductLanguage,
    copy: ProductCopy,
    actions: BookclubActions,
    enabled: Boolean = true,
) {
    BookclubButton(
        copy.text("cancelAction", language),
        actions.dismissSheet,
        variant = BookclubButtonVariant.Text,
        size = BookclubButtonSize.Medium,
        enabled = enabled,
    )
}

@Composable
private fun ClubSheetColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(BookclubSpace.containerMargin),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
    ) {
        content()
        Spacer(Modifier.height(BookclubSpace.s2))
    }
}
