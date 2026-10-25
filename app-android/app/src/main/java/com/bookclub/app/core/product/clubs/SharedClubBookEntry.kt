package com.bookclub.app.core.product.clubs

import com.bookclub.app.core.product.userbook.AnnotationKind
import kotlinx.serialization.Serializable

@Serializable
data class SharedClubBookAnnotationProfile(
    val userId: String,
    val displayName: String,
    val avatarPreset: String? = null,
)

@Serializable
data class SharedClubBookAnnotationAuthor(
    val membershipId: String,
    val profile: SharedClubBookAnnotationProfile? = null,
)

@Serializable
data class SharedClubBookAnnotation(
    val annotationId: String,
    val author: SharedClubBookAnnotationAuthor,
    val text: String? = null,
    val reaction: String? = null,
    val kind: String = AnnotationKind.NOTE,
    val page: Int? = null,
    val totalPagesSnapshot: Int? = null,
    val createdAt: String = "",
    val updatedAt: String = "",
    val visibility: String = "club",
    val notesRestricted: Boolean = false,
    val profileRestricted: Boolean = false,
) {
    val membershipId: String get() = author.membershipId
    val isReview: Boolean get() = kind == AnnotationKind.REVIEW

    val user: ClubUser
        get() {
            val profile = author.profile
            if (profileRestricted || profile == null) {
                return ClubUser(
                    id = profile?.userId ?: "restricted-$membershipId",
                    name = null,
                    avatarPreset = null,
                    isRestricted = true,
                )
            }
            return ClubUser(
                id = profile.userId,
                name = profile.displayName,
                avatarPreset = profile.avatarPreset,
            )
        }
}

/** Joined ClubBook metadata and every annotation authorized by the ClubBook endpoint.
 * Shared metadata omits the viewer's rating/progress, but its annotation projection may
 * include the viewer's explicitly Club-visible notes.
 */
@Serializable
data class SharedClubBookEntry(
    val membershipId: String,
    val user: ClubUser,
    val rating: Double? = null,
    val notes: List<String> = emptyList(),
    val trackedPages: Int? = null,
    val notesRestricted: Boolean = false,
    val annotations: List<SharedClubBookAnnotation> = emptyList(),
) {
    val visibleAnnotations: List<SharedClubBookAnnotation>
        get() = annotations.filter { !it.notesRestricted && it.text != null }

    val visibleNotes: List<String>
        get() = if (annotations.isNotEmpty()) {
            visibleAnnotations.mapNotNull { it.text }
        } else if (notesRestricted) {
            emptyList()
        } else {
            notes
        }
}
