package com.bookclub.app.feature.reactions.models

import com.bookclub.app.feature.clubs.models.ClubBookAudienceOption

internal data class PageReactionAudienceClubRow(
    val id: String,
    val name: String,
    val isRestricted: Boolean,
    val option: ClubBookAudienceOption?,
)
