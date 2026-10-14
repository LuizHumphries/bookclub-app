package com.bookclub.app.feature.sharedreading

import com.bookclub.app.feature.clubs.detail.ClubBookParticipationAction
import com.bookclub.app.feature.clubs.detail.ClubBookParticipationStatus

internal data class ClubBookParticipationPresentation(
    val status: ClubBookParticipationStatus,
    val action: ClubBookParticipationAction?,
)
