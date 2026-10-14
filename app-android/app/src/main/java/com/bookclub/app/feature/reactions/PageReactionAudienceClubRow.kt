package com.bookclub.app.feature.reactions

import com.bookclub.app.core.product.ClubBookAudienceOption

internal data class PageReactionAudienceClubRow(
    val id: String,
    val name: String,
    val isRestricted: Boolean,
    val option: ClubBookAudienceOption?,
)
