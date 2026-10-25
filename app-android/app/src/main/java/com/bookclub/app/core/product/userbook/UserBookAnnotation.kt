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
    /** Length of the text a note carried when the server migrated it into a Review; that text is kept even when longer than a new Review may be. */
    val migratedTextLength: Int? = null,
) {
    /** A Review holds 2,000 characters; a migrated one keeps the length it arrived with. */
    val editorMaxCodePoints: Int
        get() = if (isReview) maxOf(AnnotationKind.REVIEW_MAX_CODE_POINTS, migratedTextLength ?: 0) else AnnotationKind.NOTE_MAX_CODE_POINTS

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
