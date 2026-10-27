package com.bookclub.app.feature.clubs.vault.models

import com.bookclub.app.feature.clubs.models.APIClubBookAnnotation
import com.bookclub.app.feature.clubs.models.APIClubBookShared

sealed interface ClubReviewDisplay {
    data object Inline : ClubReviewDisplay
    data class Preview(val open: (APIClubBookAnnotation) -> Unit) : ClubReviewDisplay
    data class Full(val annotationID: String) : ClubReviewDisplay
    val isFull: Boolean get() = this is Full
    val openAction: ((APIClubBookAnnotation) -> Unit)? get() = (this as? Preview)?.open
}
data class OpenedClubReview(val entry: APIClubBookShared, val annotationID: String) { val id: String get() = annotationID }
