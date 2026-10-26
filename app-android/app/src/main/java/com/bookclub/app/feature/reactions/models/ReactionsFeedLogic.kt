package com.bookclub.app.feature.reactions.models

import com.bookclub.app.feature.userbook.models.APIBook
import com.bookclub.app.feature.clubs.models.ClubBookAudienceOption
import com.bookclub.app.feature.clubs.models.APIClubBook
import com.bookclub.app.feature.clubs.models.APIClubBookAnnotation
import com.bookclub.app.feature.clubs.detail.models.ClubSnapshot
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.core.product.reactions.ReactionsPrivacyFilter
import com.bookclub.app.core.product.reactions.ReactionsScope
import com.bookclub.app.core.product.reactions.ReactionsSort
import com.bookclub.app.core.product.reactions.PageReactionRow
import com.bookclub.app.core.product.reactions.pageReactionRowsSorted
import com.bookclub.app.core.product.reactions.PageReactionVisibility

internal fun matchingEdition(first: APIBook, second: APIBook): Boolean =
    first.source.equals(second.source, ignoreCase = true) &&
        (first.id == second.id ||
            (!first.externalId.isNullOrBlank() && first.externalId == second.externalId))

internal fun shouldCelebrateFirstReaction(
    hasPersonalBook: Boolean,
    ownerAnnotationsLoaded: Boolean,
    ownerPageReactionsLoaded: Boolean,
    hasExistingReaction: Boolean,
    alreadyCelebrated: Boolean,
): Boolean = hasPersonalBook && ownerAnnotationsLoaded && ownerPageReactionsLoaded &&
    !hasExistingReaction && !alreadyCelebrated

internal fun reactionsTotalPages(
    entry: LibraryBook?,
    sharedAnnotations: List<APIClubBookAnnotation>,
    clubSnapshot: ClubSnapshot?,
    activeClubBookId: String?,
): Long = maxOf(
    1L,
    entry?.noteAnnotations.orEmpty().mapNotNull { it.totalPagesSnapshot }.maxOrNull() ?: 0L,
    sharedAnnotations.mapNotNull { it.totalPagesSnapshot }.maxOrNull() ?: 0L,
    entry?.pageCount ?: 0L,
    clubSnapshot?.books
        ?.firstOrNull { it.id == activeClubBookId }?.book?.pageCount?.toLong() ?: 0L,
)

internal fun orderedReactionsFeedSections(
    pageReactions: List<PageReactionRow>,
    exactPage: Long? = null,
    privacyFilter: ReactionsPrivacyFilter = ReactionsPrivacyFilter.All,
    scope: ReactionsScope,
    sort: ReactionsSort,
): List<ReactionsFeedSection> {
    val filtered = pageReactions.filter { reaction ->
        if (scope == ReactionsScope.Yours) {
            when (privacyFilter) {
                ReactionsPrivacyFilter.All -> Unit
                ReactionsPrivacyFilter.Shared -> if (reaction.visibility == PageReactionVisibility.Private) return@filter false
                ReactionsPrivacyFilter.Private -> if (reaction.visibility != PageReactionVisibility.Private) return@filter false
            }
        }
        exactPage == null || reaction.bookPage <= exactPage &&
            (reaction.bookPageEnd ?: reaction.bookPage) >= exactPage
    }
    val grouped = filtered.groupBy { row ->
        row.bookPage to row.bookPageEnd?.takeUnless { it == row.bookPage }
    }
    val sections = grouped.map { (range, rows) ->
        ReactionsFeedSection(
            page = range.first,
            pageEnd = range.second,
            pageRows = pageReactionRowsSorted(rows, sort),
        )
    }
    return when (sort) {
        ReactionsSort.BookOrder -> sections.sortedWith(
            compareBy<ReactionsFeedSection>({ it.startPage }, { it.endPage }, { it.id }),
        )
        ReactionsSort.LatestFirst -> sections.sortedWith(
            compareByDescending<ReactionsFeedSection> { it.newestDate }
                .thenBy { it.startPage }
                .thenBy { it.endPage }
                .thenBy { it.id },
        )
    }
}

/** A selected audience option stays valid while it is eligible and its Club snapshot matches the edition. */
internal fun validSelectedClubContext(
    selectedClub: ClubBookAudienceOption?,
    audienceOptions: List<ClubBookAudienceOption>,
    snapshots: Map<String, ClubSnapshot>,
    entry: LibraryBook?,
): Boolean = selectedClub?.let { choice ->
    val remainsEligible = audienceOptions.any { option ->
        option.clubID == choice.clubID && option.clubBookID == choice.clubBookID
    }
    if (!remainsEligible) {
        false
    } else {
        val selectedSnapshot = snapshots[choice.clubID]
        // Keep a newly selected option stable while its authoritative Club snapshot loads.
        selectedSnapshot == null || (
            selectedSnapshot.club.id == choice.clubID &&
                selectedSnapshot.books.firstOrNull { it.id == choice.clubBookID }
                    ?.let { clubBook -> entry == null || matchingEdition(entry.book, clubBook.book) }
                == true
            )
    }
} ?: false

internal fun validExplicitClubContext(
    hasClubScope: Boolean,
    clubSnapshot: ClubSnapshot?,
    explicitClubBook: APIClubBook?,
    entry: LibraryBook?,
): Boolean = hasClubScope &&
    // Keep an explicit ClubBook route stable while its snapshot is loading. Once the
    // authoritative books arrive, a missing/mismatched edition invalidates the Club tab.
    (clubSnapshot == null || (explicitClubBook != null &&
        (entry == null || matchingEdition(entry.book, explicitClubBook.book))))
