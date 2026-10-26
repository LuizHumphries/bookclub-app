package com.bookclub.app.feature.clubs.models

import com.bookclub.app.feature.clubs.services.contract.APIPastReadMember
import com.bookclub.app.feature.userbook.models.APIBook

@kotlinx.serialization.Serializable
data class APIClubBook(
    val id: String,
    val clubId: String,
    val state: String,
    val registeredAt: String? = null,
    val archivedAt: String? = null,
    val pastReadAt: String? = null,
    val readOn: String? = null,
    val pastReadMembers: List<APIPastReadMember> = emptyList(),
    val shelfGraceEndsAt: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val book: APIBook,
)
