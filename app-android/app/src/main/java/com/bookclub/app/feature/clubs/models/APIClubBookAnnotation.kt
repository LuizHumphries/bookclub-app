package com.bookclub.app.feature.clubs.models

import com.bookclub.app.feature.userbook.models.UserBookAnnotationKind

@kotlinx.serialization.Serializable
data class APIClubBookAnnotation(val annotationId: String, val author: Author, val text: String? = null, val reaction: String? = null,
    val page: Long? = null, val totalPagesSnapshot: Long? = null, val createdAt: String, val updatedAt: String,
    val visibility: String, val notesRestricted: Boolean, val profileRestricted: Boolean, val kind: UserBookAnnotationKind? = null) {
    @kotlinx.serialization.Serializable
    data class Author(val membershipId: String, val profile: Profile? = null) {
        @kotlinx.serialization.Serializable
        data class Profile(val userId: String, val displayName: String, val avatarPreset: String? = null)
    }
    val id: String get() = annotationId
    val isReview: Boolean get() = kind == UserBookAnnotationKind.REVIEW
    val membershipId: String get() = author.membershipId
    val user: APIClubUser get() = author.profile?.takeUnless { profileRestricted }?.let {
        APIClubUser(it.userId, it.displayName, it.avatarPreset)
    } ?: APIClubUser(author.profile?.userId ?: "restricted-$membershipId", null, null, true)
}

@kotlinx.serialization.Serializable
data class APIClubBookAnnotationsPage(val items: List<APIClubBookAnnotation>, val page: Int, val hasNextPage: Boolean)
