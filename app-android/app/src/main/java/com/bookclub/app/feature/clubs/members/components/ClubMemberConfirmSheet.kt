package com.bookclub.app.feature.clubs.members.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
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

internal enum class ClubMemberConfirmAction { Block, Remove }

@Composable
internal fun ClubMemberConfirmSheet(action: ClubMemberConfirmAction, memberName: String, service: ClubService,
    clubID: String, membershipID: String, copy: BookclubCopy, isClubWritable: Boolean,
    onConfirmed: (APIClubMembership?) -> Unit) {
    val dismiss = LocalDismiss.current
    val scope = com.bookclub.app.ui.LocalBookclubTaskScope.current
    var isWorking by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val block = action == ClubMemberConfirmAction.Block
    fun confirm() {
        if (!isClubWritable || isWorking) return
        isWorking = true; errorMessage = null
        scope.launch {
            try {
                val result = if (block) service.blockMembership(clubID, membershipID) else { service.removeMembership(clubID, membershipID); null }
                dismiss(); onConfirmed(result)
            } catch (error: CancellationException) { throw error
            } catch (error: Throwable) { errorMessage = localizedAPIErrorMessage(error, copy, copy.text("clubMemberActionFailed"))
            } finally { isWorking = false }
        }
    }
    BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None, topPadding = BookclubSpace.stackSm, bottomPadding = BookclubSpace.s2) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            Text(copy.text(if (block) "clubBlockMemberTitle" else "clubRemoveMemberTitle"), style = BookclubThemeValues.type.headlineMedium)
            Text(memberName, style = BookclubThemeValues.type.bodyLarge)
            Text(copy.text(if (block) "clubBlockMemberBody" else "clubRemoveMemberBody"), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
            errorMessage?.let { BookclubNotice(it, true) }
            BookclubButton(copy.text(if (block) "clubBlockMember" else "clubRemoveMember"), ::confirm,
                variant = BookclubButtonVariant.Danger, size = BookclubButtonSize.Medium, enabled = !isWorking && isClubWritable, isLoading = isWorking)
            BookclubButton(copy.cancelAction, dismiss, variant = BookclubButtonVariant.Text, size = BookclubButtonSize.Medium)
        }
    }
}
