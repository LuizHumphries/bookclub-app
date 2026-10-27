package com.bookclub.app.feature.communitynotes.models

import com.bookclub.app.feature.clubs.services.contract.SafetyReportTarget

internal val SafetyReportTarget.id: String
    get() = when (this) {
        is SafetyReportTarget.SharedNote -> "shared-note:$clubID:$clubBookID:$membershipID:$annotationID"
        is SafetyReportTarget.PageReaction -> "page-reaction:$clubID:$clubBookID:$membershipID:$reactionID"
        is SafetyReportTarget.MemberProfile -> "member:$clubID:$membershipID"
        is SafetyReportTarget.ClubDetails -> "club:$clubID"
        is SafetyReportTarget.CommunityNote -> "community-note:$bookID:$noteID"
    }
