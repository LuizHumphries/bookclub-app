package com.bookclub.app.feature.library.models

/** Typed failures from Library-owned review operations. */
sealed class BookReviewError(message: String) : Exception(message) {
    data object NotesChanged : BookReviewError("The review changed before this operation completed")
    data object Unavailable : BookReviewError("The review is unavailable")
    data object ReviewAlreadyExists : BookReviewError("A review already exists for this book")
}
