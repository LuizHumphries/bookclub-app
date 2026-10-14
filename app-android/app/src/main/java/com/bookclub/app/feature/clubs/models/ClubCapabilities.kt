package com.bookclub.app.feature.clubs.models

internal data class ClubCapabilities(
    val canInvite: Boolean,
    val canManageInvitations: Boolean,
    val canManageBooks: Boolean,
    val canAddBook: Boolean,
    val canAddPastRead: Boolean,
    val canStartReading: Boolean,
    val canViewSharedReadingDetails: Boolean,
    val canSettings: Boolean,
    val canManageMembers: Boolean,
    val canDelete: Boolean,
    val canClose: Boolean,
    val canReopen: Boolean,
    val canLeave: Boolean,
    val canTransfer: Boolean,
) {
    val hasMenu: Boolean
        get() = canInvite || canManageInvitations || canAddBook || canAddPastRead || canSettings || canDelete ||
            canClose || canReopen || canLeave || canTransfer || canViewSharedReadingDetails
}
