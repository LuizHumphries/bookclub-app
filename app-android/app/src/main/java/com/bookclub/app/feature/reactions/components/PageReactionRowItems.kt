package com.bookclub.app.feature.reactions.components

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.reactions.PageReactionHideRequest
import com.bookclub.app.core.product.reactions.PageReactionRow
import com.bookclub.app.core.product.reactions.PageReactionTarget
import com.bookclub.app.core.product.reactions.ReactionsScope
import com.bookclub.app.core.product.safety.SafetyReportTarget
import com.bookclub.app.feature.reactions.models.pageReactionMediaSource

/** PageReaction rows of one expanded section. */
internal fun LazyListScope.pageReactionRowItems(
    rows: List<PageReactionRow>,
    scope: ReactionsScope,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    pageReactionTarget: PageReactionTarget,
    activeClubId: String?,
    activeClubBookId: String?,
    viewerMembershipId: String?,
    viewerName: String?,
    viewerImage: String?,
    onDelete: (PageReactionRow) -> Unit,
    onAudience: (PageReactionRow) -> Unit,
) {
    items(rows, key = { row -> "page-reaction-row-${row.reactionId}" }) { row ->
        PageReactionRowView(
            row = row,
            scope = scope,
            copy = copy,
            language = language,
            onDelete = { onDelete(row) },
            onAudience = { onAudience(row) },
            mediaSource = pageReactionMediaSource(
                row = row,
                target = pageReactionTarget,
                loadMedia = actions.loadPageReactionMedia,
            ),
            onHide = if (scope == ReactionsScope.Club && row.isViewer && row.membershipId != null) {
                {
                    actions.hidePageReactionFromClub(
                        PageReactionHideRequest(
                            target = PageReactionTarget(
                                clubId = activeClubId,
                                clubBookId = activeClubBookId,
                            ),
                            bookPage = row.bookPage,
                            reactionId = row.reactionId,
                        )
                    )
                }
            } else {
                null
            },
            onReport = {
                val clubId = activeClubId ?: return@PageReactionRowView
                val clubBookId = activeClubBookId ?: return@PageReactionRowView
                val membershipId = row.membershipId ?: return@PageReactionRowView
                if (viewerMembershipId != null && !row.isViewer && !row.profileRestricted &&
                    !row.contentRestricted && row.content != null
                ) {
                    actions.reportSafetyConcern(
                        SafetyReportTarget.PageReaction(
                            clubId = clubId,
                            clubBookId = clubBookId,
                            membershipId = membershipId,
                            reactionId = row.reactionId,
                        ),
                    )
                }
            },
            canMutateViewer = pageReactionTarget.isOwner ||
                (scope == ReactionsScope.Club && viewerMembershipId != null && row.isViewer && row.membershipId != null),
            viewerIdentityKnown = viewerMembershipId != null,
            viewerName = viewerName,
            viewerImage = viewerImage,
        )
    }
}
