package com.bookclub.app.feature.clubs.members.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.localizedAPIErrorMessage
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.services.*
import com.bookclub.app.feature.clubs.services.contract.MembershipAction
import com.bookclub.app.feature.clubs.services.contract.SafetyReportTarget
import com.bookclub.app.feature.clubs.vault.SafetyReportSheet
import com.bookclub.app.ui.LocalDismiss
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClubMemberActionsSheet(clubID: String, membership: APIClubMembership, service: ClubService, copy: BookclubCopy,
    isClubWritable: Boolean, canReport: Boolean, onReport: () -> Unit, onChanged: (APIClubMembership?) -> Unit) {
    val dismiss = LocalDismiss.current
    val scope = com.bookclub.app.ui.LocalBookclubTaskScope.current
    var isSaving by remember { mutableStateOf(false) }
    var confirmation by remember { mutableStateOf<ClubMemberConfirmAction?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val memberName = membership.user?.let { if (it.isRestricted) copy.text("clubMemberRestrictedFallback") else it.name } ?: copy.text("clubMemberFallback")
    val actions = if (isClubWritable) listOf(MembershipAction.Promote, MembershipAction.Demote, MembershipAction.Unblock,
        MembershipAction.Block, MembershipAction.Remove).filter { it in membership.availableActions.orEmpty() } else emptyList()
    fun save(action: MembershipAction) {
        if (!isClubWritable || isSaving) return
        isSaving = true; errorMessage = null
        scope.launch {
            try { onChanged(service.changeMembership(clubID, membership.id, action)); dismiss()
            } catch (error: CancellationException) { throw error
            } catch (error: Throwable) { errorMessage = localizedAPIErrorMessage(error, copy, copy.text("clubMemberActionFailed"))
            } finally { isSaving = false }
        }
    }
    BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None, topPadding = BookclubSpace.s4, bottomPadding = BookclubSpace.s2) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            Column(Modifier.padding(bottom = BookclubSpace.stackSm), verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                Text(copy.text("clubMemberActions"), style = BookclubThemeValues.type.headlineMedium)
                Text(memberName, style = BookclubThemeValues.type.bodyLarge, color = BookclubThemeValues.colors.onSurfaceVariant)
            }
            if (!isClubWritable) BookclubNotice(copy.text("clubClosedNotice"), false)
            errorMessage?.let { BookclubNotice(it, true) }
            if (membership.user?.isRestricted == true) BookclubNotice(copy.text("clubMemberRestrictedNotice"), false)
            if (actions.isNotEmpty()) BookclubCard(contentPadding = BookclubSpace.zero, contentSpacing = BookclubSpace.zero) {
                actions.forEachIndexed { index, action ->
                    val remove = action == MembershipAction.Remove
                    val block = action == MembershipAction.Block
                    val key = when (action) { MembershipAction.Promote -> "clubPromoteMember"; MembershipAction.Demote -> "clubDemoteMember"; MembershipAction.Unblock -> "clubUnblockMember"; MembershipAction.Block -> "clubBlockMember"; else -> "clubRemoveMember" }
                    val icon = when (action) { MembershipAction.Promote -> Icons.Outlined.ArrowCircleUp; MembershipAction.Demote -> Icons.Outlined.ArrowCircleDown; MembershipAction.Unblock -> Icons.Outlined.LockOpen; MembershipAction.Block -> Icons.Outlined.Block; else -> Icons.Outlined.PersonRemove }
                    val tint = when { remove -> BookclubThemeValues.colors.onErrorContainer; block -> BookclubThemeValues.colors.error; action == MembershipAction.Demote -> BookclubThemeValues.colors.onSurfaceVariant; else -> BookclubThemeValues.colors.primary }
                    ClubMemberActionRow(copy.text(key), icon, tint,
                        if (remove) BookclubThemeValues.colors.onErrorContainer else if (block) BookclubThemeValues.colors.error else BookclubThemeValues.colors.onSurface,
                        if (remove) BookclubThemeValues.colors.errorContainer else Color.Transparent,
                        { when (action) { MembershipAction.Block -> confirmation = ClubMemberConfirmAction.Block; MembershipAction.Remove -> confirmation = ClubMemberConfirmAction.Remove; else -> save(action) } },
                        enabled = !isSaving)
                    if (index != actions.lastIndex) BookclubDivider()
                }
            }
            if (canReport) BookclubButton(copy.text("safetyReportProfileAction"), { onReport(); dismiss() }, variant = BookclubButtonVariant.Text, size = BookclubButtonSize.Medium)
            BookclubButton(copy.cancelAction, dismiss, variant = BookclubButtonVariant.Text, size = BookclubButtonSize.Medium)
        }
    }
    confirmation?.let { action ->
        ModalBottomSheet(onDismissRequest = { confirmation = null }) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

            CompositionLocalProvider(LocalDismiss provides { confirmation = null }) {
                ClubMemberConfirmSheet(action, memberName, service, clubID, membership.id, copy, isClubWritable) { onChanged(it); dismiss() }
            }
        }
    }
}
