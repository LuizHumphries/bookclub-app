package com.bookclub.app.feature.sharedreading

import com.bookclub.app.ui.ClubBookParticipationAction
import com.bookclub.app.ui.ClubBookParticipationStatus

internal data class ClubBookParticipationPresentation(
    val status: ClubBookParticipationStatus,
    val action: ClubBookParticipationAction?,
)
