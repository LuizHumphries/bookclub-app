package com.bookclub.app.core.product.reactions

import com.bookclub.app.core.product.clubs.SharedClubBookAnnotation
import com.bookclub.app.core.product.userbook.UserBookAnnotation
import com.bookclub.app.core.product.userbook.UserBookAnnotationAudience
import com.bookclub.app.core.product.userbook.UserBookAnnotationVisibility
import java.time.Instant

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
    val authorAvatarPreset: String?,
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
                authorAvatarPreset = null,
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
        authorAvatarPreset = profile.visibleAvatarPreset,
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

internal fun String.toInstantOrNull(): Instant? = runCatching { Instant.parse(this) }.getOrNull()
