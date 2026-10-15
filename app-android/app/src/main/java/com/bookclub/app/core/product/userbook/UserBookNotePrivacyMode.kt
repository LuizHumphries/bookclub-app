package com.bookclub.app.core.product.userbook

/**
 * UI policy for the personal-book notes section. This is not a persisted
 * annotation audience; explicit ClubBook IDs remain on each `club` annotation.
 */
enum class UserBookNotePrivacyMode {
    AllClubs,
    AllPrivate,
    PerClub,
    ;

    /** Use a safe audience for a new note until explicit Club targets are chosen. */
    fun defaultNewNoteAudience(): UserBookAnnotationAudience = when (this) {
        AllClubs -> UserBookAnnotationAudience.AllClubs
        AllPrivate, PerClub -> UserBookAnnotationAudience.Private
    }

    /** "Share with community" is offered for a new note only when it lands in a shareable audience. */
    val offersCommunityShare: Boolean
        get() = defaultNewNoteAudience().visibility.isSharableWithCommunity
}
