package com.bookclub.app.feature.reactions.components

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.reactions.ReactionProjection
import com.bookclub.app.core.product.reactions.ReactionsScope
import com.bookclub.app.core.product.safety.SafetyReportTarget

/** Legacy annotation reaction rows of one expanded section. */
internal fun LazyListScope.reactionRowItems(
    sectionId: String,
    rows: List<ReactionProjection>,
    scope: ReactionsScope,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    userBookId: String?,
    activeClubId: String?,
    activeClubBookId: String?,
    viewerMembershipId: String?,
    viewerName: String?,
    viewerAvatarPreset: String?,
    onAudience: (ReactionProjection) -> Unit,
    onDelete: (ReactionProjection) -> Unit,
) {
    items(rows, key = { row -> "reactions-row-$sectionId-${row.annotationId}" }) { row ->
        ReactionRow(
            row = row,
            scope = scope,
            copy = copy,
            language = language,
            onAudience = { onAudience(row) },
            onDelete = { onDelete(row) },
            onHide = {
                if (userBookId != null && activeClubId != null && activeClubBookId != null && row.isViewer) {
                    actions.hideBookReactionFromClub(
                        userBookId,
                        row.annotationId,
                        activeClubId,
                        activeClubBookId,
                    )
                }
            },
            onReport = {
                if (activeClubId != null && activeClubBookId != null && !row.isViewer && row.viewerIdentityKnown) {
                    row.membershipId?.let { membershipId ->
                        actions.reportSafetyConcern(
                            SafetyReportTarget.SharedNote(
                                clubId = activeClubId,
                                clubBookId = activeClubBookId,
                                membershipId = membershipId,
                                annotationId = row.annotationId,
                            ),
                        )
                    }
                }
            },
            canMutateViewer = userBookId != null,
            viewerIdentityKnown = viewerMembershipId != null,
            viewerName = viewerName,
            viewerAvatarPreset = viewerAvatarPreset,
        )
    }
}
