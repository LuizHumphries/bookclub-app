package com.bookclub.app.feature.reactions.models

import com.bookclub.app.core.product.catalog.CatalogBook
import com.bookclub.app.core.product.clubs.ClubBook
import com.bookclub.app.core.product.clubs.ClubBookAudienceOption
import com.bookclub.app.core.product.clubs.ClubSnapshot
import com.bookclub.app.core.product.clubs.SharedClubBookAnnotation
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.core.product.reactions.ReactionProjection
import com.bookclub.app.core.product.reactions.ReactionsPrivacyFilter
import com.bookclub.app.core.product.userbook.UserBookAnnotation
import com.bookclub.app.core.product.userbook.UserBookAnnotationVisibility

internal fun matchingEdition(first: CatalogBook, second: CatalogBook): Boolean =
    first.source.equals(second.source, ignoreCase = true) &&
        (first.id == second.id ||
            (!first.externalId.isNullOrBlank() && first.externalId == second.externalId))

internal fun personalReactionRows(
    entry: LibraryEntry?,
    privacyFilter: ReactionsPrivacyFilter,
): List<ReactionProjection> = entry?.let { row ->
    com.bookclub.app.core.product.reactions.reactionProjections(row.noteAnnotations)
}.orEmpty().filter { row ->
    when (privacyFilter) {
        ReactionsPrivacyFilter.All -> true
        ReactionsPrivacyFilter.Shared -> row.audience?.visibility in setOf(
            UserBookAnnotationVisibility.AllClubs,
            UserBookAnnotationVisibility.Club,
        )
        ReactionsPrivacyFilter.Private -> row.audience?.visibility == UserBookAnnotationVisibility.Private
    }
}

internal fun clubReactionRows(
    userBookId: String?,
    entry: LibraryEntry?,
    activeClubId: String?,
    activeClubBookId: String?,
    clubSnapshot: ClubSnapshot?,
    sharedAnnotations: List<SharedClubBookAnnotation>,
    personalByID: Map<String, UserBookAnnotation>,
): List<ReactionProjection> = if (activeClubId != null && activeClubBookId != null) {
    com.bookclub.app.core.product.reactions.reactionProjections(
        annotations = sharedAnnotations,
        personalById = personalByID,
        viewerMembershipId = clubSnapshot?.club?.viewerMembership?.id,
    )
        // Once the personal annotation collection has loaded, it is the local
        // authority for the viewer's accepted mutation. A stale Club response
        // must not resurrect a reaction that was deleted or hidden locally.
        .filterNot { row ->
            if (!row.isViewer || userBookId == null || entry?.userBook?.annotations == null) {
                false
            } else {
                val personal = personalByID[row.annotationId]
                val audience = personal?.audience
                personal == null || personal.reaction == null || when (audience?.visibility) {
                    UserBookAnnotationVisibility.AllClubs -> true
                    UserBookAnnotationVisibility.Club -> activeClubBookId in audience.canonicalClubBookIds
                    UserBookAnnotationVisibility.Private,
                    UserBookAnnotationVisibility.Unknown,
                    null -> false
                }.not()
            }
        }
} else {
    emptyList()
}

internal fun reactionsTotalPages(
    entry: LibraryEntry?,
    sharedAnnotations: List<SharedClubBookAnnotation>,
    clubSnapshot: ClubSnapshot?,
    activeClubBookId: String?,
): Int = maxOf(
    1,
    entry?.noteAnnotations.orEmpty().mapNotNull { it.totalPagesSnapshot }.maxOrNull() ?: 0,
    sharedAnnotations.mapNotNull { it.totalPagesSnapshot }.maxOrNull() ?: 0,
    entry?.pageCount ?: 0,
    clubSnapshot?.books
        ?.firstOrNull { it.id == activeClubBookId }?.book?.pageCount ?: 0,
)

/** A selected audience option stays valid while it is eligible and its Club snapshot matches the edition. */
internal fun validSelectedClubContext(
    selectedClub: ClubBookAudienceOption?,
    audienceOptions: List<ClubBookAudienceOption>,
    snapshots: Map<String, ClubSnapshot>,
    entry: LibraryEntry?,
): Boolean = selectedClub?.let { choice ->
    val remainsEligible = audienceOptions.any { option ->
        option.clubId == choice.clubId && option.clubBookId == choice.clubBookId
    }
    if (!remainsEligible) {
        false
    } else {
        val selectedSnapshot = snapshots[choice.clubId]
        // Keep a newly selected option stable while its authoritative Club snapshot loads.
        selectedSnapshot == null || (
            selectedSnapshot.club.id == choice.clubId &&
                selectedSnapshot.books.firstOrNull { it.id == choice.clubBookId }
                    ?.let { clubBook -> entry == null || matchingEdition(entry.book, clubBook.book) }
                == true
            )
    }
} ?: false

internal fun validExplicitClubContext(
    hasClubScope: Boolean,
    clubSnapshot: ClubSnapshot?,
    explicitClubBook: ClubBook?,
    entry: LibraryEntry?,
): Boolean = hasClubScope &&
    // Keep an explicit ClubBook route stable while its snapshot is loading. Once the
    // authoritative books arrive, a missing/mismatched edition invalidates the Club tab.
    (clubSnapshot == null || (explicitClubBook != null &&
        (entry == null || matchingEdition(entry.book, explicitClubBook.book))))
