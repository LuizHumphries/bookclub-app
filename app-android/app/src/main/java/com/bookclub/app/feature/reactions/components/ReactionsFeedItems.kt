package com.bookclub.app.feature.reactions.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.reactions.PageReactionRow
import com.bookclub.app.core.product.reactions.PageReactionHideRequest
import com.bookclub.app.core.product.reactions.PageReactionTarget
import com.bookclub.app.core.product.reactions.ReactionsScope
import com.bookclub.app.feature.reactions.models.ReactionsFeedSection
import com.bookclub.app.ui.theme.BookclubSpace

/** Loading, empty and sectioned feed content below the controls. */
internal fun LazyListScope.reactionsFeedItems(
    copy: ProductCopy,
    language: ProductLanguage,
    scope: ReactionsScope,
    loading: Boolean,
    hasRows: Boolean,
    exactPage: Long?,
    displayedSections: List<ReactionsFeedSection>,
    expandedGroups: Set<String>,
    onToggleSection: (String, Boolean) -> Unit,
    onShowAll: () -> Unit,
    onHide: (PageReactionHideRequest) -> Unit,
    onReport: (com.bookclub.app.feature.clubs.services.contract.SafetyReportTarget) -> Unit,
    activeClubId: String?,
    activeClubBookId: String?,
    viewerMembershipId: String?,
    viewerName: String?,
    viewerAvatarPreset: String?,
    pageReactionTarget: PageReactionTarget,
    onPageDelete: (PageReactionRow) -> Unit,
    onPageAudience: (PageReactionRow) -> Unit,
) {
    when {
        loading && !hasRows -> item(key = "reactions-loading") {
            ReactionsLoadingState(
                label = copy.text("reactionsLoading", language),
                isClub = scope == ReactionsScope.Club,
                modifier = Modifier.padding(top = BookclubSpace.pageSection),
            )
        }
        exactPage != null && displayedSections.isEmpty() -> {
            item(key = "reactions-exact-page-empty") {
                ReactionsExactPageEmptyState(
                    page = exactPage,
                    copy = copy,
                    language = language,
                    onShowAll = onShowAll,
                )
            }
        }
        displayedSections.isEmpty() -> item(key = "reactions-empty") {
            ReactionsEmptyState(scope = scope, copy = copy, language = language)
        }
        else -> {
            // A page range remains one section, with the PageReaction rows expanded inside it.
            displayedSections.forEachIndexed { sectionIndex, section ->
                val expanded = section.id in expandedGroups
                item(key = "reactions-header-${section.id}") {
                    MergedReactionSectionHeader(
                        section = section,
                        expanded = expanded,
                        copy = copy,
                        language = language,
                        modifier = Modifier.padding(
                            top = if (sectionIndex == 0) BookclubSpace.fieldGroup else BookclubSpace.zero,
                        ),
                        onToggle = { onToggleSection(section.id, expanded) },
                    )
                }
                if (expanded) {
                    pageReactionRowItems(
                        rows = section.pageRows,
                        scope = scope,
                        copy = copy,
                        language = language,
                        onHide = onHide,
                        onReport = onReport,
                        pageReactionTarget = pageReactionTarget,
                        activeClubId = activeClubId,
                        activeClubBookId = activeClubBookId,
                        viewerMembershipId = viewerMembershipId,
                        viewerName = viewerName,
                        viewerAvatarPreset = viewerAvatarPreset,
                        onDelete = onPageDelete,
                        onAudience = onPageAudience,
                    )
                }
            }
            if (exactPage != null) {
                item(key = "reactions-show-all") {
                    ReactionsShowAllAction(
                        label = copy.text("reactionsShowAll", language),
                        onClick = onShowAll,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = BookclubSpace.stackSm),
                    )
                }
            }
        }
    }
}
