package com.bookclub.app.feature.clubs.members

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubMembership
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.theme.BookclubSpace

/** The roster card: one row per membership, separated by dividers. */
@Composable
internal fun ClubMembersList(
    memberships: List<ClubMembership>,
    copy: ProductCopy,
    language: ProductLanguage,
    isManageable: Boolean,
    canReport: (ClubMembership) -> Boolean,
    onSelect: (ClubMembership) -> Unit,
) {
    val pressInteractionSource = remember { MutableInteractionSource() }
    BookclubCard(
        contentPadding = BookclubSpace.zero,
        contentSpacing = BookclubSpace.zero,
        pressInteractionSource = pressInteractionSource,
    ) {
        memberships.forEachIndexed { index, membership ->
            ClubMemberRow(
                membership = membership,
                copy = copy,
                language = language,
                isManageable = isManageable,
                canReport = canReport(membership),
                pressInteractionSource = pressInteractionSource,
                onSelect = { onSelect(membership) },
            )
            if (index != memberships.lastIndex) BookclubDivider()
        }
    }
}
