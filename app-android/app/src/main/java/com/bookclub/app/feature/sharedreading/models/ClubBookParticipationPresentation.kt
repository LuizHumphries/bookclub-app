package com.bookclub.app.feature.sharedreading.models

import com.bookclub.app.feature.clubs.detail.models.ClubBookParticipationAction
import com.bookclub.app.feature.clubs.detail.models.ClubBookParticipationStatus

internal data class ClubBookParticipationPresentation(
    val status: ClubBookParticipationStatus,
    val action: ClubBookParticipationAction?,
)
