package com.bookclub.app.feature.clubs.detail

import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.product.clubs.ClubSnapshot
import com.bookclub.app.core.product.safety.SafetyReportTarget
import com.bookclub.app.feature.clubs.models.ClubCapabilities
import com.bookclub.app.feature.sharedreading.*
import com.bookclub.app.ui.components.BookclubBackHeader
import com.bookclub.app.ui.components.BookclubDropdownMenuItem
import com.bookclub.app.ui.components.BookclubIconButton

@Composable
internal fun ClubDetailTopBar(
    snapshot: ClubSnapshot,
    capabilities: ClubCapabilities,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
    showBookCollection: Boolean,
) {
    val language = state.language
    var menuOpen by remember(snapshot.club.id) { mutableStateOf(false) }
    BookclubBackHeader(
        copy.text("backAction", language),
        actions.closeDetail,
        trailing = {
            if (snapshot.club.id.isNotEmpty()) {
                Box {
                    BookclubIconButton(
                        icon = Icons.Outlined.MoreHoriz,
                        contentDescription = copy.text("clubMoreActions", language),
                        onClick = { menuOpen = true },
                        enabled = !state.product.clubs.isMutating,
                    )
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        BookclubDropdownMenuItem(
                            label = copy.text("safetyReportClubAction", language),
                            onClick = {
                                menuOpen = false
                                actions.reportSafetyConcern(SafetyReportTarget.ClubDetails(snapshot.club.id))
                            },
                        )
                        if (showBookCollection) {
                            BookclubDropdownMenuItem(
                                label = copy.text("sharedReadingViewAllBooks", language),
                                icon = Icons.Outlined.AutoStories,
                                onClick = {
                                    menuOpen = false
                                    actions.showSheet(ProductSheet.ClubBooks(snapshot.club.id))
                                },
                            )
                        }
                        if (snapshot.club.readingMode == "shared_reading" &&
                            capabilities.canViewSharedReadingDetails) {
                            BookclubDropdownMenuItem(
                                label = copy.text("sharedReadingDetails", language),
                                icon = Icons.Outlined.AutoStories,
                                onClick = {
                                    menuOpen = false
                                    actions.openDetail(AppRoute.SharedReading(snapshot.club.id))
                                },
                            )
                        }
                        if (capabilities.canInvite) {
                            BookclubDropdownMenuItem(
                                label = copy.text("clubInviteAction", language),
                                icon = Icons.Outlined.PersonAdd,
                                onClick = {
                                    menuOpen = false
                                    actions.showSheet(ProductSheet.ClubInvite(snapshot.club.id))
                                },
                            )
                        }
                        if (capabilities.canManageInvitations) {
                            BookclubDropdownMenuItem(
                                label = copy.text("clubInvitationsAction", language),
                                icon = Icons.Outlined.Email,
                                onClick = {
                                    menuOpen = false
                                    actions.openDetail(AppRoute.ClubInvitations(snapshot.club.id))
                                },
                            )
                        }
                        if (capabilities.canAddBook || capabilities.canAddPastRead) {
                            BookclubDropdownMenuItem(
                                label = copy.text("clubAddBookAction", language),
                                icon = Icons.Outlined.Add,
                                onClick = {
                                    menuOpen = false
                                    actions.showSheet(ProductSheet.ClubBookPicker(snapshot.club.id))
                                },
                            )
                        }
                        if (capabilities.canTransfer) {
                            BookclubDropdownMenuItem(
                                label = copy.text("clubTransferOwnershipAction", language),
                                icon = Icons.Outlined.SwapHoriz,
                                onClick = {
                                    menuOpen = false
                                    actions.openDetail(AppRoute.ClubOwnershipTransfer(snapshot.club.id))
                                },
                            )
                        }
                        if (capabilities.canLeave && snapshot.club.viewerMembership?.role != "owner") {
                            BookclubDropdownMenuItem(
                                label = copy.text("clubLeaveAction", language),
                                destructive = true,
                                onClick = {
                                    menuOpen = false
                                    actions.showSheet(ProductSheet.ClubLeave(snapshot.club.id))
                                },
                            )
                        }
                        if (capabilities.canSettings || capabilities.canDelete) {
                            BookclubDropdownMenuItem(
                                label = copy.text("clubSettingsAction", language),
                                icon = Icons.Outlined.Settings,
                                onClick = {
                                    menuOpen = false
                                    actions.showSheet(ProductSheet.ClubSettings(snapshot.club.id))
                                },
                            )
                        }
                        if (capabilities.canReopen) {
                            BookclubDropdownMenuItem(
                                label = copy.text("clubReopenAction", language),
                                icon = Icons.Outlined.LockOpen,
                                onClick = {
                                    menuOpen = false
                                    actions.closeOrReopenClub(snapshot.club.id, true)
                                },
                            )
                        }
                        if (capabilities.canClose) {
                            BookclubDropdownMenuItem(
                                label = copy.text("clubCloseAction", language),
                                icon = Icons.Outlined.Lock,
                                destructive = true,
                                onClick = {
                                    menuOpen = false
                                    actions.showSheet(ProductSheet.ClubLifecycle(snapshot.club.id, "close"))
                                },
                            )
                        }
                        if (capabilities.canDelete) {
                            BookclubDropdownMenuItem(
                                label = copy.text("clubDeleteAction", language),
                                icon = Icons.Outlined.Delete,
                                destructive = true,
                                onClick = {
                                    menuOpen = false
                                    actions.showSheet(ProductSheet.ClubDelete(snapshot.club.id))
                                },
                            )
                        }
                    }
                }
            }
        },
    )
}
