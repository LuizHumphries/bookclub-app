package com.bookclub.app.feature.communitynotes.models

import kotlinx.serialization.Serializable

@Serializable
data class CommunityNotesPage(
    val page: Int,
    val limit: Int,
    val hasNextPage: Boolean,
    val total: Long? = null,
    val items: List<CommunityNote>,
)
