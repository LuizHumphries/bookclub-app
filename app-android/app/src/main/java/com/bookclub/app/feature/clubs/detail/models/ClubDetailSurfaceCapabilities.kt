package com.bookclub.app.feature.clubs.detail.models

import com.bookclub.app.feature.clubs.models.ClubBookPolicy
import com.bookclub.app.feature.clubs.books.management.models.ClubBookManagementCapability
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.services.contract.ClubAction
import com.bookclub.app.feature.clubs.services.contract.MembershipAction

data class ClubDetailSurfaceCapabilities(
    val canInvite: Boolean = false,
    val canManageInvitations: Boolean = false,
    val canAddClubBook: Boolean = false,
    val canAddPastRead: Boolean = false,
    val canStartClubReading: Boolean = false,
    val canManageSharedReading: Boolean = false,
    val canViewSharedReadingDetails: Boolean = false,
    val canEditSettings: Boolean = false,
    val canManageMembers: Boolean = false,
    val canDeleteClubBook: Boolean = false,
    val canDeleteClub: Boolean = false,
    val canCloseClub: Boolean = false,
    val canReopenClub: Boolean = false,
    val canLeaveClub: Boolean = false,
    val canTransferOwnership: Boolean = false,
    val readableContentVisible: Boolean = false,
    val isRefreshing: Boolean = false,
) {
    fun allowsMutation(capability: Boolean): Boolean = capability && !isRefreshing
    val hasRenderableMenuAction: Boolean get() = canInvite || canManageInvitations || canEditSettings || canDeleteClub || canCloseClub || canReopenClub || canLeaveClub || canTransferOwnership
    val hasActionMenuEntry: Boolean get() = hasRenderableMenuAction
    val hasVisibleActions: Boolean get() = hasRenderableMenuAction
    val canEditClub: Boolean get() = canEditSettings
    val canManageClubSettings: Boolean get() = canEditSettings || canDeleteClub
    val canDelete: Boolean get() = canDeleteClub
    val canClose: Boolean get() = canCloseClub
    val canReopen: Boolean get() = canReopenClub
    val canEdit: Boolean get() = canEditSettings
    val canLeave: Boolean get() = canLeaveClub

    companion object {
        fun empty(): ClubDetailSurfaceCapabilities = ClubDetailSurfaceCapabilities()
        fun resolve(club: APIClub?, memberships: List<APIClubMembership>? = null,
                    clubBookPolicy: ClubBookPolicy? = null, isRefreshing: Boolean = false): ClubDetailSurfaceCapabilities {
            if (club == null) return empty()
            val roster = memberships ?: listOfNotNull(club.viewerMembership)
            val viewer = club.viewerMembership
            val matching = viewer?.let { row -> roster.filter { it.id == row.id }.singleOrNull() }
            val coherent = viewer != null && matching != null && viewer.role in setOf("owner", "admin", "member") &&
                viewer.role == matching.role && viewer.state == matching.state
            val active = coherent && viewer?.state == "active"
            val open = club.state == ClubState.Open
            val manager = active && ClubAccess.canManage(viewer?.role)
            val manageBooks = ClubBookManagementCapability.canManage(club, roster)
            return ClubDetailSurfaceCapabilities(
                canInvite = active && open && ClubAccess.canIssueInvitation(club),
                canManageInvitations = active && open && ClubAccess.canManageInvitations(club),
                canAddClubBook = active && manageBooks && clubBookPolicy?.isAtCapacity != true,
                canAddPastRead = active && manageBooks,
                canStartClubReading = active && open,
                canManageSharedReading = active && open && manager,
                canViewSharedReadingDetails = active && club.state != ClubState.Unknown && viewer?.role == "member",
                canEditSettings = active && open && ClubAction.Edit in club.availableActions,
                canManageMembers = manager && open,
                canDeleteClubBook = active && manageBooks,
                canDeleteClub = active && open && ClubAction.Delete in club.availableActions,
                canCloseClub = active && open && ClubAction.Close in club.availableActions,
                canReopenClub = active && club.state == ClubState.Closed && ClubAction.Reopen in club.availableActions,
                canLeaveClub = club.state != ClubState.Unknown && coherent && viewer?.state in setOf("active", "blocked") &&
                    matching?.availableActions?.contains(MembershipAction.LeaveClub) == true,
                canTransferOwnership = active && viewer?.role == "owner" && roster.any {
                    it.id != viewer.id && it.availableActions?.contains(MembershipAction.TransferOwnership) == true
                },
                readableContentVisible = true, isRefreshing = isRefreshing,
            )
        }
    }
}

typealias ClubDetailToolbarCapabilities = ClubDetailSurfaceCapabilities
typealias ClubLifecycleCapabilities = ClubDetailSurfaceCapabilities
