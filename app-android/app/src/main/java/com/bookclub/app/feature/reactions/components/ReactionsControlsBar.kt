package com.bookclub.app.feature.reactions.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.core.product.reactions.ReactionsPrivacyFilter
import com.bookclub.app.core.product.reactions.ReactionsScope
import com.bookclub.app.core.product.reactions.ReactionsSort
import com.bookclub.app.ui.theme.BookclubReactionsPageMetric
import com.bookclub.app.ui.theme.BookclubSpace

/** Privacy filter, sort and jump-to-page controls; stacks them for narrow widths or large fonts. */
@Composable
internal fun ReactionsControlsBar(
    copy: ProductCopy,
    language: ProductLanguage,
    scope: ReactionsScope,
    privacyFilter: ReactionsPrivacyFilter,
    hasPersonalScope: Boolean,
    filterMenuOpen: Boolean,
    onFilterMenuChange: (Boolean) -> Unit,
    onFilter: (ReactionsPrivacyFilter) -> Unit,
    sort: ReactionsSort,
    sortMenuOpen: Boolean,
    onSortMenuChange: (Boolean) -> Unit,
    onSort: (ReactionsSort) -> Unit,
    loading: Boolean,
    onJump: () -> Unit,
) {
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .padding(top = BookclubSpace.fieldGroup),
    ) {
        val fontScale = LocalDensity.current.fontScale
        val stackControls = maxWidth <
            BookclubReactionsPageMetric.minimumTextColumn * 2 + BookclubSpace.s6 ||
            fontScale > 1f
        Column(Modifier.fillMaxWidth()) {
            ReactionsPrivacyControl(
                copy = copy,
                language = language,
                filter = if (scope == ReactionsScope.Club) ReactionsPrivacyFilter.Shared else privacyFilter,
                enabled = scope == ReactionsScope.Yours && hasPersonalScope,
                showsDisclosure = scope == ReactionsScope.Yours,
                menuOpen = filterMenuOpen,
                onMenuChange = onFilterMenuChange,
                onFilter = onFilter,
            )
            Spacer(Modifier.size(BookclubSpace.s1))
            if (stackControls) {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                ReactionsSortControl(
                    copy = copy,
                    language = language,
                    sort = sort,
                    menuOpen = sortMenuOpen,
                    onMenuChange = onSortMenuChange,
                    onSort = onSort,
                )
                ReactionsJumpControl(
                    label = copy.text("reactionsJumpToPage", language),
                    enabled = !loading,
                    onClick = onJump,
                )
            }
            } else {
                Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                ) {
                    Box(Modifier.weight(1f)) {
                    ReactionsSortControl(
                        copy = copy,
                        language = language,
                        sort = sort,
                        menuOpen = sortMenuOpen,
                        onMenuChange = onSortMenuChange,
                        onSort = onSort,
                    )
                    }
                    Box(Modifier.weight(1f)) {
                    ReactionsJumpControl(
                        label = copy.text("reactionsJumpToPage", language),
                        enabled = !loading,
                        onClick = onJump,
                    )
                    }
                }
            }
        }
    }
}
