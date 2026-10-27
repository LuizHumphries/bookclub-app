package com.bookclub.app.feature.clubs.members.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.clubs.models.APIClubMembership
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.theme.BookclubSpace

/** The roster card: one row per membership, separated by dividers. */
@Composable
internal fun ClubMembersList(
    memberships: List<APIClubMembership>,
    copy: BookclubCopy,
    isManageable: Boolean,
    canReport: (APIClubMembership) -> Boolean,
    onSelect: (APIClubMembership) -> Unit,
) {
    BookclubCard(
        contentPadding = BookclubSpace.zero,
        contentSpacing = BookclubSpace.zero,
    ) {
        memberships.forEachIndexed { index, membership ->
            ClubMemberRow(
                membership = membership,
                copy = copy,
                isManageable = isManageable,
                canReport = canReport(membership),
                        onSelect = { onSelect(membership) },
            )
            if (index != memberships.lastIndex) BookclubDivider()
        }
    }
}
