package com.bookclub.app.core.product.userbook

import kotlinx.serialization.Serializable

@Serializable
data class UserBookAnnotation(
    val annotationId: String,
    val ownerUserBookId: String,
    val readingRecordId: String? = null,
    val text: String? = null,
    val reaction: String? = null,
    /** "note" or "review"; older payloads omit it, which reads as a note. */
    val kind: String = AnnotationKind.NOTE,
    val visibility: String = "all_clubs",
    val clubBookIds: List<String> = emptyList(),
    val page: Int? = null,
    val totalPagesSnapshot: Int? = null,
    val createdAt: String = "",
    val updatedAt: String = "",
    /** Older payloads omit it, which reads as not shared. Only meaningful for non-private notes. */
    val sharedWithCommunity: Boolean = false,
) {
    val isReview: Boolean get() = kind == AnnotationKind.REVIEW

    /** The switch is offered where the server accepts it: never for a private note. */
    val canShareWithCommunity: Boolean
        get() = UserBookAnnotationVisibility.fromWire(visibility).isSharableWithCommunity

    /** Returns a validated mutation audience when the server supplied a known shape. */
    val audience: UserBookAnnotationAudience?
        get() = runCatching {
            UserBookAnnotationAudience(
                visibility = UserBookAnnotationVisibility.fromWire(visibility),
                clubBookIds = clubBookIds,
            )
        }.getOrNull()
}

/** Note texts in server order; the one review per book is presented separately. */
fun List<UserBookAnnotation>.noteTexts(): List<String> =
    filterNot { it.isReview }.mapNotNull { it.text }
