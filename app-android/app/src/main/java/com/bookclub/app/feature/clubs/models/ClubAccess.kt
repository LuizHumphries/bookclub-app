package com.bookclub.app.feature.clubs.models

object ClubAccess {
    fun canManage(role: String?): Boolean = role == "owner" || role == "admin"
    fun canManageInvitations(club: APIClub?): Boolean = club?.viewerMembership?.let {
        it.state == "active" && canManage(it.role)
    } == true
    fun canViewReadingHistory(role: String?): Boolean = canManage(role)
    fun canIssueInvitation(club: APIClub?): Boolean = club?.state == ClubState.Open && canManageInvitations(club)
}
