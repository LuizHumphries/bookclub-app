package com.bookclub.app.feature.communitynotes.models

import com.bookclub.app.feature.userbook.models.UserBookAnnotationKind
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Anonymous by contract: there is no author, avatar or Club projection. */
@Serializable
data class CommunityNote(
    @SerialName("noteId") val noteID: String,
    val text: String? = null,
    val restricted: Boolean,
    val createdAt: String,
    val updatedAt: String,
    val kind: UserBookAnnotationKind = UserBookAnnotationKind.REVIEW,
) {
    val id: String get() = noteID
}
