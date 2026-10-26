package com.bookclub.app.feature.clubs.members.models

import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.feature.clubs.models.APIClubMembership
import com.bookclub.app.feature.clubs.models.ClubAccess

internal object ClubMemberChange {
    fun isClubGone(error: Throwable): Boolean = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue == "NOT_FOUND"
    fun toast(from: APIClubMembership, to: APIClubMembership?, copy: BookclubCopy): String? = when {
        to == null -> copy.text("clubMemberRemovedToast")
        to.role != from.role -> copy.text(if (ClubAccess.canManage(to.role)) "clubMemberPromotedToast" else "clubMemberDemotedToast")
        to.state != from.state -> copy.text(if (to.state == "blocked") "clubMemberBlockedToast" else "clubMemberUnblockedToast")
        else -> null
    }
}
