package com.bookclub.app.core.product

import com.bookclub.app.feature.clubs.displayName
import java.security.MessageDigest
import java.time.Instant

/** PATCH fields intentionally distinguish an unchanged value from an explicit null. */
sealed interface AnnotationPatch {
    data object Omit : AnnotationPatch
    data object Null : AnnotationPatch
    data class Value(val value: String) : AnnotationPatch
}

/** The contract reaction vocabulary with an additive fallback for newer server values. */
sealed interface ReactionKind {
    val wireValue: String

    data object Excited : ReactionKind { override val wireValue = "excited" }
    data object Moved : ReactionKind { override val wireValue = "moved" }
    data object Surprised : ReactionKind { override val wireValue = "surprised" }
    data object Confused : ReactionKind { override val wireValue = "confused" }
    data object Sad : ReactionKind { override val wireValue = "sad" }
    data class Unknown(override val wireValue: String) : ReactionKind

    companion object {
        fun fromWire(value: String): ReactionKind = when (value) {
            "excited" -> Excited
            "moved" -> Moved
            "surprised" -> Surprised
            "confused" -> Confused
            "sad" -> Sad
            else -> Unknown(value)
        }
    }
}

enum class ReactionsScope { Yours, Club }
enum class ReactionsSort { BookOrder, LatestFirst }
enum class ReactionsPrivacyFilter { All, Shared, Private }

/**
 * An explicit ClubBook destination is authoritative. Only the non-explicit reactions route may
 * use a reader-selected or loaded audience target to expose the Club scope.
 */
internal fun hasClubReactionsChoice(
    hasExplicitClubRoute: Boolean,
    validExplicitContext: Boolean,
    hasSelectedTarget: Boolean,
    validSelectedTarget: Boolean,
    hasLoadedTarget: Boolean,
): Boolean = if (hasExplicitClubRoute) {
    validExplicitContext
} else if (hasSelectedTarget) {
    validSelectedTarget
} else {
    hasLoadedTarget
}

/**
 * API text limits are Unicode-scalar limits, rather than Kotlin UTF-16 code-unit limits. Keep
 * the UI and transport validation on the same boundary so an emoji cannot be split in half.
 */
internal fun String.takeCodePoints(max: Int): String {
    require(max >= 0) { "max must be non-negative" }
    val count = codePointCount(0, length)
    if (count <= max) return this
    return substring(0, offsetByCodePoints(0, max))
}

internal fun String.hasAtMostCodePoints(max: Int): Boolean {
    require(max >= 0) { "max must be non-negative" }
    return codePointCount(0, length) <= max
}

/** A typed destination that can carry one or both independently valid scopes. */
data class ReactionsRoute(
    val userBookId: String? = null,
    val clubId: String? = null,
    val clubBookId: String? = null,
    val initialScope: ReactionsScope,
) {
    val hasPersonalScope: Boolean get() = !userBookId.isNullOrBlank()
    val hasClubScope: Boolean get() = !clubId.isNullOrBlank() && !clubBookId.isNullOrBlank()
    val isValid: Boolean get() = hasPersonalScope || hasClubScope
}

data class ReactionProjection(
    val annotationId: String,
    val reaction: ReactionKind,
    val text: String?,
    val readingRecordId: String? = null,
    val page: Int?,
    val totalPagesSnapshot: Int?,
    val audience: UserBookAnnotationAudience?,
    val membershipId: String?,
    val authorName: String?,
    val authorImage: String?,
    val isViewer: Boolean,
    val viewerIdentityKnown: Boolean = false,
    val profileRestricted: Boolean,
    val notesRestricted: Boolean,
    val createdAt: String,
    val updatedAt: String,
)

data class ReactionGroup(
    val page: Int?,
    val rows: List<ReactionProjection>,
) {
    val id: String get() = page?.toString() ?: "whole-book"
    val count: Int get() = rows.size
    val newestDate: Instant get() = rows.mapNotNull { it.createdAt.toInstantOrNull() }.maxOrNull() ?: Instant.MIN
}

fun reactionProjections(annotations: List<UserBookAnnotation>): List<ReactionProjection> =
    annotations.mapNotNull { annotation ->
        annotation.reaction?.let {
            ReactionProjection(
                annotationId = annotation.annotationId,
                reaction = ReactionKind.fromWire(it),
                text = annotation.text,
                readingRecordId = annotation.readingRecordId,
                page = annotation.page,
                totalPagesSnapshot = annotation.totalPagesSnapshot,
                audience = annotation.audience,
                membershipId = null,
                authorName = null,
                authorImage = null,
                isViewer = true,
                viewerIdentityKnown = true,
                profileRestricted = false,
                notesRestricted = false,
                createdAt = annotation.createdAt,
                updatedAt = annotation.updatedAt,
            )
        }
    }

/** Applies restrictions before grouping; cached reaction/text cannot leak into a masked row. */
fun reactionProjections(
    annotations: List<SharedClubBookAnnotation>,
    personalById: Map<String, UserBookAnnotation> = emptyMap(),
    viewerMembershipId: String? = null,
): List<ReactionProjection> = annotations.mapNotNull { annotation ->
    if (annotation.notesRestricted || annotation.reaction == null) return@mapNotNull null
    val profile = annotation.user
    val personal = personalById[annotation.annotationId]
    ReactionProjection(
        annotationId = annotation.annotationId,
        reaction = ReactionKind.fromWire(annotation.reaction),
        text = annotation.text,
        readingRecordId = personal?.readingRecordId,
        page = annotation.page,
        totalPagesSnapshot = annotation.totalPagesSnapshot,
        audience = personal?.audience,
        membershipId = annotation.membershipId,
        authorName = profile.visibleName,
        authorImage = profile.visibleImage,
        isViewer = viewerMembershipId != null && annotation.membershipId == viewerMembershipId,
        viewerIdentityKnown = viewerMembershipId != null,
        profileRestricted = annotation.profileRestricted,
        notesRestricted = annotation.notesRestricted,
        createdAt = annotation.createdAt,
        updatedAt = annotation.updatedAt,
    )
}

/** Groups records in one pass, with deterministic timestamp/ID ordering. */
fun groupedReactions(rows: List<ReactionProjection>, sort: ReactionsSort = ReactionsSort.BookOrder): List<ReactionGroup> {
    val groups = LinkedHashMap<Int?, MutableList<ReactionProjection>>()
    rows.forEach { row -> groups.getOrPut(row.page) { mutableListOf() }.add(row) }
    val grouped = groups.map { (page, values) ->
        val sortedRows = when (sort) {
            ReactionsSort.BookOrder -> values.sortedWith(compareBy<ReactionProjection>({ it.createdAt.toInstantOrNull() ?: Instant.MIN }, { it.annotationId }))
            ReactionsSort.LatestFirst -> values.sortedWith(compareByDescending<ReactionProjection> { it.createdAt.toInstantOrNull() ?: Instant.MIN }.thenByDescending { it.annotationId })
        }
        ReactionGroup(page, sortedRows)
    }
    return when (sort) {
        ReactionsSort.BookOrder -> grouped.sortedWith(compareBy<ReactionGroup> { it.page == null }.thenBy { it.page ?: Int.MAX_VALUE })
        ReactionsSort.LatestFirst -> grouped.sortedWith(
            compareByDescending<ReactionGroup> { it.newestDate }
                .thenBy { it.page == null }
                .thenBy { it.page ?: Int.MAX_VALUE }
        )
    }
}

fun reactionGroupsOnPage(page: Int, groups: List<ReactionGroup>): List<ReactionGroup> = groups.filter { it.page == page }
fun reactionPreview(group: ReactionGroup, expanded: Boolean, collapsed: Boolean = false): List<ReactionProjection> = when {
    collapsed -> emptyList()
    expanded -> group.rows
    else -> group.rows.take(2)
}
fun reactionRemainingCount(group: ReactionGroup, expanded: Boolean, collapsed: Boolean = false): Int =
    if (collapsed || expanded) 0 else (group.rows.size - 2).coerceAtLeast(0)

/** Converts all-clubs to explicit remaining ClubBooks because the API cannot encode an exclusion. */
fun audienceAfterHidingFromClub(
    audience: UserBookAnnotationAudience?,
    clubBookId: String,
    eligibleClubBookIds: List<String>,
): UserBookAnnotationAudience? {
    audience ?: return null
    return when (audience.visibility) {
        UserBookAnnotationVisibility.Club -> {
            if (clubBookId !in audience.canonicalClubBookIds) return null
            val remaining = audience.canonicalClubBookIds.filterNot { it == clubBookId }
            if (remaining.isEmpty()) UserBookAnnotationAudience.Private else UserBookAnnotationAudience.selectedClubs(remaining)
        }
        UserBookAnnotationVisibility.AllClubs -> {
            if (clubBookId !in eligibleClubBookIds) return null
            val remaining = eligibleClubBookIds.distinct().sorted().filterNot { it == clubBookId }
            if (remaining.isEmpty()) UserBookAnnotationAudience.Private else UserBookAnnotationAudience.selectedClubs(remaining)
        }
        UserBookAnnotationVisibility.Private,
        UserBookAnnotationVisibility.Unknown -> null
    }
}

private fun String.toInstantOrNull(): Instant? = runCatching { Instant.parse(this) }.getOrNull()

/**
 * The server-owned PageReaction feed is kept beside the legacy annotation projection.  Keeping
 * the two inputs separate until presentation lets a restricted PageReaction fail closed while
 * preserving every legacy annotation row.
 */
data class ReactionsUiState(
    val ownerRows: Map<String, List<APIUserBookPageReaction>> = emptyMap(),
    val firstReactionCelebratedUserBookIds: Set<String> = emptySet(),
    val clubRows: Map<String, List<APIClubBookPageReaction>> = emptyMap(),
    val ownerLoadingIds: Set<String> = emptySet(),
    val clubLoadingKeys: Set<String> = emptySet(),
    val ownerErrors: Map<String, String> = emptyMap(),
    val clubErrors: Map<String, String> = emptyMap(),
    val mutatingKeys: Set<String> = emptySet(),
    val mutationErrors: Map<String, String> = emptyMap(),
    val audienceOptionsLoadedIds: Set<String> = emptySet(),
    val audienceOptionsErrors: Map<String, String> = emptyMap(),
)

internal fun shouldCelebrateFirstReaction(
    hasPersonalBook: Boolean,
    ownerAnnotationsLoaded: Boolean,
    ownerPageReactionsLoaded: Boolean,
    hasExistingReaction: Boolean,
    alreadyCelebrated: Boolean,
): Boolean = hasPersonalBook &&
    ownerAnnotationsLoaded &&
    ownerPageReactionsLoaded &&
    !hasExistingReaction &&
    !alreadyCelebrated

data class PageReactionTarget(
    val userBookId: String? = null,
    val clubId: String? = null,
    val clubBookId: String? = null,
) {
    val isOwner: Boolean get() = !userBookId.isNullOrBlank()
    val isClub: Boolean get() = !clubId.isNullOrBlank() && !clubBookId.isNullOrBlank()
    val key: String get() = when {
        isOwner -> "user:$userBookId"
        isClub -> "club:$clubId:$clubBookId"
        else -> "invalid"
    }
}

data class PageReactionCreateRequest(
    val target: PageReactionTarget,
    val bookPage: Int,
    val bookPageEnd: Int? = null,
    val content: PageReactionContentInput,
    val visibility: PageReactionVisibility,
    val clubBookIds: List<String> = emptyList(),
)

data class PageReactionMutationRequest(
    val target: PageReactionTarget,
    /** The immutable start page used in every mutation path, including range rows. */
    val bookPage: Int,
    val reactionId: String,
)

data class PageReactionAudienceUpdateRequest(
    val target: PageReactionTarget,
    val bookPage: Int,
    val reactionId: String,
    val visibility: PageReactionVisibility,
    val clubBookIds: List<String> = emptyList(),
)

/** A viewer Hide action from a Club projection. The owner audience is resolved privately. */
data class PageReactionHideRequest(
    val target: PageReactionTarget,
    val bookPage: Int,
    val reactionId: String,
)

/** Protected media fetch input; [bookPage] remains the immutable range start. */
data class PageReactionMediaRequest(
    val target: PageReactionTarget,
    val bookPage: Int,
    val reactionId: String,
)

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
    val authorImage: String?,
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
    authorImage = null,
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
    authorImage = author?.profile?.image,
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

data class MergedReactionsSection(
    val page: Int?,
    val pageEnd: Int?,
    val legacyRows: List<ReactionProjection>,
    val pageRows: List<PageReactionRow>,
) {
    val id: String get() = "${page ?: "whole"}-${pageEnd ?: "single"}"
    val count: Int get() = legacyRows.size + pageRows.size
    val startPage: Int get() = page ?: 0
    val newestDate: Instant
        get() = (legacyRows.mapNotNull { it.createdAt.toInstantOrNull() } +
            pageRows.mapNotNull { it.createdAt.toInstantOrNull() }).maxOrNull() ?: Instant.MIN
    fun containsPage(requestedPage: Int): Boolean =
        page != null && requestedPage >= page && requestedPage <= (pageEnd ?: page)
}

data class MergedReactionSectionRows(
    val legacyRows: List<ReactionProjection>,
    val pageRows: List<PageReactionRow>,
)

fun mergedReactionSectionRows(
    section: MergedReactionsSection,
    expanded: Boolean,
): MergedReactionSectionRows = if (expanded) {
    MergedReactionSectionRows(section.legacyRows, section.pageRows)
} else {
    MergedReactionSectionRows(emptyList(), emptyList())
}

/** Merges equal exact-page rows and keeps ranges as their own immutable section. */
fun mergedReactionSections(
    legacyGroups: List<ReactionGroup>,
    pageRows: List<PageReactionRow>,
    sort: ReactionsSort,
): List<MergedReactionsSection> {
    val legacyByKey = legacyGroups.associateBy { it.page to null }
    val pageByKey = pageRows.groupBy { row ->
        row.bookPage to row.bookPageEnd?.takeUnless { end -> end == row.bookPage }
    }
    val keys = (legacyByKey.keys + pageByKey.keys).distinct()
    val sections = keys.map { (page, end) ->
        val legacy = legacyByKey[page to end]?.rows.orEmpty()
        val pageRowsForSection = pageByKey[page to end].orEmpty()
        MergedReactionsSection(
            page = page,
            pageEnd = end,
            legacyRows = legacy,
            pageRows = pageReactionRowsSorted(pageRowsForSection, sort),
        )
    }
    return if (sort == ReactionsSort.BookOrder) {
        sections.sortedWith(compareBy<MergedReactionsSection>({ it.page == null }, { it.startPage }, { it.pageEnd ?: it.startPage }, { it.id }))
    } else {
        sections.sortedWith(compareByDescending<MergedReactionsSection> { it.newestDate }
            .thenBy { it.page == null }
            .thenBy { it.startPage }
            .thenBy { it.pageEnd ?: it.startPage }
            .thenBy { it.id })
    }
}

/** Returns owner/Club feed rows that cover a page without duplicating range rows. */
fun mergedReactionSectionsOnPage(
    page: Int,
    sections: List<MergedReactionsSection>,
): List<MergedReactionsSection> = sections.filter { it.containsPage(page) }

/** A semantic idempotency fingerprint; media bytes never enter the durable mutation journal. */
internal fun PageReactionContentInput.semanticFingerprint(): String {
    // Length-prefix every field so user-provided separators cannot make two payloads share a
    // mutation identity. Empty and omitted captions intentionally normalize to the same field.
    fun field(value: String): String = "${value.length}:$value"
    val fields = when (this) {
        is PageReactionContentInput.Text -> listOf("text", value)
        is PageReactionContentInput.Emoji -> listOf("emoji", value)
        is PageReactionContentInput.Image -> listOf("image", dataUrl, altText, caption.orEmpty())
        is PageReactionContentInput.Gif -> listOf("gif", dataUrl, altText, caption.orEmpty())
    }
    val canonical = fields.joinToString(separator = "", transform = ::field)
    return MessageDigest.getInstance("SHA-256")
        .digest(canonical.toByteArray(Charsets.UTF_8))
        .joinToString("") { byte -> "%02x".format(byte) }
}
