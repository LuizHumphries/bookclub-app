package com.bookclub.app.core.copy

import com.bookclub.app.app.links.InvitationFailureCategory

internal fun BookclubCopy.clubEnterFailed(code: String?, category: InvitationFailureCategory = InvitationFailureCategory.Deterministic): String =
    text("clubEnterFailed", variant = when (code) {
        "INVITATION_EXPIRED", "TOKEN_EXPIRED" -> 1
        "INVITATION_REVOKED" -> 2
        "INVITATION_ALREADY_ACCEPTED" -> 3
        "MEMBERSHIP_ALREADY_EXISTS" -> 4
        "INVITATION_NOT_FOUND", "INVALID_TOKEN" -> 5
        "CLUB_CAPACITY_REACHED" -> 6
        "CLUB_CLOSED" -> 7
        "USER_CLUB_LIMIT_REACHED" -> 8
        "UNAUTHORIZED_AFTER_HANDOFF" -> 9
        "UNAUTHORIZED" -> 10
        else -> when (category) {
            InvitationFailureCategory.Connectivity -> 11
            InvitationFailureCategory.UnexpectedResponse -> 12
            InvitationFailureCategory.Deterministic, InvitationFailureCategory.Unauthorized -> 13
        }
    })
