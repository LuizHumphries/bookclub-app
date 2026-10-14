package com.bookclub.app.feature.reactions.models

import com.bookclub.app.core.product.clubs.ClubBookAudienceOption

internal data class PageReactionAudienceClubRow(
    val id: String,
    val name: String,
    val isRestricted: Boolean,
    val option: ClubBookAudienceOption?,
)
