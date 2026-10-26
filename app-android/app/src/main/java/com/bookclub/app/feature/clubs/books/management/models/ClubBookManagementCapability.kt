package com.bookclub.app.feature.clubs.books.management.models

import com.bookclub.app.feature.clubs.detail.models.ClubSnapshot
import com.bookclub.app.feature.clubs.models.*

object ClubBookManagementCapability {
    fun canManage(club: APIClub?, memberships: List<APIClubMembership>): Boolean {
        val viewer = club?.viewerMembership ?: return false
        if (club.state != ClubState.Open || viewer.state != "active" || !ClubAccess.canManage(viewer.role)) return false
        val roster = memberships.filter { it.id == viewer.id }.singleOrNull() ?: return false
        return roster.state == "active" && roster.role == viewer.role
    }
    fun canManage(snapshot: ClubSnapshot?): Boolean = snapshot?.let { canManage(it.club, it.memberships) } == true
    fun canArchive(book: APIClubBook, snapshot: ClubSnapshot?): Boolean = canManage(snapshot) && book.clubId == snapshot?.club?.id && book.state == "available"
    fun canUnarchive(book: APIClubBook, snapshot: ClubSnapshot?): Boolean = canManage(snapshot) && book.clubId == snapshot?.club?.id && book.state == "archived"
    fun canDelete(book: APIClubBook, snapshot: ClubSnapshot?): Boolean = canManage(snapshot) && book.clubId == snapshot?.club?.id && book.state in setOf("available", "archived", "past_read")
}
