package com.bookclub.app.core.product.reactions

import com.bookclub.app.feature.clubs.models.displayName

/** A lossless, restriction-safe row for the merged Android feed. */
data class PageReactionRow(
    val reactionId: String,
    val bookPage: Int,
    val bookPageEnd: Int?,
    val content: PageReactionContent?,
    val visibility: PageReactionVisibility,
    val clubBookIds: List<String>,
    val createdAt: String,
    val updatedAt: String,
    val authorName: String?,
    val authorAvatarPreset: String?,
    val membershipId: String? = null,
    val isViewer: Boolean,
    val profileRestricted: Boolean,
    val contentRestricted: Boolean,
)

fun APIUserBookPageReaction.toPageReactionRow(): PageReactionRow = PageReactionRow(
    reactionId = reactionId,
    bookPage = bookPage,
    bookPageEnd = bookPageEnd,
    content = content.takeUnless { contentRestricted },
    visibility = visibility,
    clubBookIds = clubBookIds,
    createdAt = createdAt,
    updatedAt = updatedAt,
    authorName = null,
    authorAvatarPreset = null,
    membershipId = null,
    isViewer = true,
    profileRestricted = profileRestricted,
    contentRestricted = contentRestricted,
)

fun APIClubBookPageReaction.toPageReactionRow(viewerMembershipId: String?): PageReactionRow = PageReactionRow(
    reactionId = reactionId,
    bookPage = bookPage,
    bookPageEnd = bookPageEnd,
    content = content.takeUnless { contentRestricted },
    visibility = visibility,
    clubBookIds = emptyList(),
    createdAt = createdAt,
    updatedAt = updatedAt,
    authorName = author?.profile?.displayName,
    authorAvatarPreset = author?.profile?.avatarPreset.takeUnless { profileRestricted },
    membershipId = author?.membershipId,
    isViewer = viewerMembershipId != null && author.membershipId == viewerMembershipId,
    profileRestricted = profileRestricted || author.profile == null,
    contentRestricted = contentRestricted,
)

fun pageReactionContainsPage(row: PageReactionRow, page: Int): Boolean =
    page >= row.bookPage && page <= (row.bookPageEnd ?: row.bookPage)

fun pageReactionContainsPage(reaction: APIUserBookPageReaction, page: Int): Boolean =
    page >= reaction.bookPage && page <= (reaction.bookPageEnd ?: reaction.bookPage)

fun pageReactionContainsPage(reaction: APIClubBookPageReaction, page: Int): Boolean =
    page >= reaction.bookPage && page <= (reaction.bookPageEnd ?: reaction.bookPage)

/**
 * Converts a viewer's Club-scoped Hide action into one owner audience mutation. Club feeds do
 * not expose the owner's target IDs, so callers must pass the private owner projection here.
 * Returning null is deliberate fail-closed behavior for an already-private or incomplete row.
 */
fun pageReactionAudienceAfterHidingFromClub(
    reaction: APIUserBookPageReaction,
    clubBookId: String,
    eligibleClubBookIds: List<String>,
): Pair<PageReactionVisibility, List<String>>? = when (reaction.visibility) {
    PageReactionVisibility.Private -> null
    PageReactionVisibility.Club -> {
        if (clubBookId !in reaction.clubBookIds) {
            null
        } else {
            val remaining = reaction.clubBookIds.distinct().sorted().filterNot { it == clubBookId }
            if (remaining.isEmpty()) {
                PageReactionVisibility.Private to emptyList()
            } else {
                PageReactionVisibility.Club to remaining
            }
        }
    }
    PageReactionVisibility.AllClubs -> {
        val eligible = eligibleClubBookIds.distinct().sorted()
        if (clubBookId !in eligible) {
            null
        } else {
            val remaining = eligible.filterNot { it == clubBookId }
            if (remaining.isEmpty()) {
                PageReactionVisibility.Private to emptyList()
            } else {
                PageReactionVisibility.Club to remaining
            }
        }
    }
}

fun pageReactionRowsForPrivacy(
    rows: List<PageReactionRow>,
    filter: ReactionsPrivacyFilter,
): List<PageReactionRow> = rows.filter { row ->
    when (filter) {
        ReactionsPrivacyFilter.All -> true
        ReactionsPrivacyFilter.Shared -> row.visibility != PageReactionVisibility.Private
        ReactionsPrivacyFilter.Private -> row.visibility == PageReactionVisibility.Private
    }
}

private fun PageReactionRow.endSortKey(): Int = bookPageEnd ?: bookPage

/**
 * Canonical ordering is shared by the owner and Club projections.  It is deliberately based on
 * the range start/end, creation time and ID, so an API page boundary or a timestamp tie cannot
 * reorder a mixed feed.
 */
fun pageReactionRowsSorted(rows: List<PageReactionRow>, sort: ReactionsSort): List<PageReactionRow> =
    if (sort == ReactionsSort.BookOrder) {
        rows.sortedWith(compareBy<PageReactionRow>({ it.bookPage }, { it.endSortKey() }, { it.createdAt }, { it.reactionId }))
    } else {
        rows.sortedWith(compareByDescending<PageReactionRow> { it.createdAt }
            .thenBy { it.bookPage }
            .thenBy { it.endSortKey() }
            .thenByDescending { it.reactionId })
    }
