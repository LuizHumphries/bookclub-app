package com.bookclub.app.feature.clubs.detail.models

import com.bookclub.app.feature.sharedreading.*

internal enum class ClubBookParticipationStatus {
    Archived,
    PastRead,
    Unavailable,
    Pending,
    NotStarted,
    Reading,
    Paused,
    Read,
    Abandoned,
    Withdrawn,
    UnknownOutcome,
}
