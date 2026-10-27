package com.bookclub.app.feature.clubs.detail.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.detail.models.ClubDetailSurfaceCapabilities
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import com.bookclub.app.app.AppRoute
import com.bookclub.app.ui.LocalNavigation
import com.bookclub.app.ui.LocalDismiss

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClubDetailTopBar(clubID: String, hasClub: Boolean, copy: BookclubCopy, capabilities: ClubDetailSurfaceCapabilities,
    hasInlineBookCollection: Boolean, isSharedReadingMode: Boolean, isRefreshing: Boolean, isLifecycleWorking: Boolean, canStartLeave: Boolean,
    isOwnershipTransferRefreshing: Boolean, isLeaveBlockingClubMutations: Boolean, onViewAllBooks: () -> Unit,
    onInvite: () -> Unit, onReportClub: () -> Unit, onAddBook: () -> Unit, onTransferOwnership: () -> Unit, onLeave: () -> Unit,
    onOpenSettings: () -> Unit, onReopen: () -> Unit, onClose: () -> Unit, onDelete: () -> Unit) {
    val navigate = LocalNavigation.current; val dismiss = LocalDismiss.current
    var expanded by remember { mutableStateOf(false) }
    CenterAlignedTopAppBar(title = {}, navigationIcon = { BookclubIconButton(Icons.AutoMirrored.Outlined.ArrowBack, copy.text("backAction"), dismiss) }, actions = {
        if (hasClub && (!hasInlineBookCollection || capabilities.hasActionMenuEntry || capabilities.canAddClubBook || capabilities.canAddPastRead || capabilities.canViewSharedReadingDetails)) Box {
            BookclubIconButton(Icons.Outlined.MoreHoriz, copy.text("clubMoreActions"), { expanded = true }, enabled = !isLeaveBlockingClubMutations && !isOwnershipTransferRefreshing)
            DropdownMenu(expanded, { expanded = false }) {
                fun action(callback: () -> Unit): () -> Unit = { expanded = false; callback() }
                if (!hasInlineBookCollection) BookclubDropdownMenuItem(copy.text("sharedReadingViewAllBooks"), action(onViewAllBooks), icon = Icons.Outlined.AutoStories)
                if (isSharedReadingMode && capabilities.canViewSharedReadingDetails) BookclubDropdownMenuItem(copy.text("sharedReadingDetails"), action { navigate(AppRoute.SharedReading(clubID)) }, icon = Icons.Outlined.AutoStories)
                if (isRefreshing) BookclubDropdownMenuItem(copy.text("clubLifecycleRefreshing"), {}, icon = Icons.Outlined.Sync, enabled = false)
                if (capabilities.canInvite) BookclubDropdownMenuItem(copy.text("clubInviteAction"), action(onInvite), icon = Icons.Outlined.PersonAdd, enabled = capabilities.allowsMutation(capabilities.canInvite))
                BookclubDropdownMenuItem(copy.text("safetyReportClubAction"), action(onReportClub), icon = Icons.Outlined.Flag)
                if (capabilities.canManageInvitations) BookclubDropdownMenuItem(copy.text("clubInvitationsAction"), action { navigate(AppRoute.ClubInvitations(clubID)) }, icon = Icons.Outlined.Email)
                if (capabilities.canAddClubBook || capabilities.canAddPastRead) BookclubDropdownMenuItem(copy.text("clubAddBookAction"), action(onAddBook), icon = Icons.Outlined.Add, enabled = capabilities.allowsMutation(capabilities.canAddClubBook || capabilities.canAddPastRead))
                if (capabilities.canTransferOwnership) BookclubDropdownMenuItem(copy.text("clubTransferOwnershipAction"), action(onTransferOwnership), icon = Icons.Outlined.Groups, enabled = capabilities.allowsMutation(capabilities.canTransferOwnership) && !isOwnershipTransferRefreshing)
                if (canStartLeave) BookclubDropdownMenuItem(copy.text("clubLeaveAction"), action(onLeave), destructive = true, enabled = capabilities.allowsMutation(capabilities.canLeaveClub))
                if (capabilities.canManageClubSettings) BookclubDropdownMenuItem(copy.text("clubSettingsAction"), action(onOpenSettings), icon = Icons.Outlined.Settings, enabled = capabilities.allowsMutation(capabilities.canManageClubSettings))
                if (capabilities.canReopenClub) BookclubDropdownMenuItem(copy.text("clubReopenAction"), action(onReopen), icon = Icons.Outlined.LockOpen, enabled = !isLifecycleWorking && capabilities.allowsMutation(capabilities.canReopenClub))
                if (capabilities.canCloseClub) BookclubDropdownMenuItem(copy.text("clubCloseAction"), action(onClose), icon = Icons.Outlined.Lock, destructive = true, enabled = !isLifecycleWorking && capabilities.allowsMutation(capabilities.canCloseClub))
                if (capabilities.canDeleteClub) BookclubDropdownMenuItem(copy.text("clubDeleteAction"), action(onDelete), icon = Icons.Outlined.Delete, destructive = true, enabled = capabilities.allowsMutation(capabilities.canDeleteClub))
            }
        }
    })
}
