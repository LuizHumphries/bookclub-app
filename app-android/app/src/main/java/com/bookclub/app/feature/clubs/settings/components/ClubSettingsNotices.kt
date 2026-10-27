package com.bookclub.app.feature.clubs.settings.components

import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.models.APIClub
import com.bookclub.app.feature.clubs.models.ClubState
import com.bookclub.app.ui.components.BookclubNotice

@Composable
internal fun ClubSettingsNotices(club: APIClub, copy: BookclubCopy) {
    if (club.isRestricted) BookclubNotice(copy.text("clubRestrictedNotice"), false)
    if (club.state.isReadOnly) BookclubNotice(copy.text(if (club.state == ClubState.Closed) "clubClosedNotice" else "clubUnknownStateNotice"), false)
}
