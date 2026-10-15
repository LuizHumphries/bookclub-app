package com.bookclub.app.feature.reactions.components

import androidx.compose.foundation.lazy.LazyListScope
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.reactions.ReactionsPrivacyFilter
import com.bookclub.app.core.product.reactions.ReactionsScope
import com.bookclub.app.core.product.reactions.ReactionsSort

/** Header, controls bar and add action as the first feed item. */
internal fun LazyListScope.reactionsControlsItem(
    copy: ProductCopy,
    language: ProductLanguage,
    bookTitle: String,
    clubIdentity: String?,
    hasBothScopes: Boolean,
    scope: ReactionsScope,
    privacyFilter: ReactionsPrivacyFilter,
    hasPersonalScope: Boolean,
    showAddAction: Boolean,
    filterMenuOpen: Boolean,
    onFilterMenuChange: (Boolean) -> Unit,
    onFilter: (ReactionsPrivacyFilter) -> Unit,
    sort: ReactionsSort,
    sortMenuOpen: Boolean,
    onSortMenuChange: (Boolean) -> Unit,
    onSort: (ReactionsSort) -> Unit,
    loading: Boolean,
    onJump: () -> Unit,
    addEnabled: Boolean,
    sparkleTrigger: Int,
    onBack: () -> Unit,
    onChooseScope: (ReactionsScope) -> Unit,
    onAdd: () -> Unit,
) {
    item(key = "reactions-controls") {
        ReactionsHeader(
            copy = copy,
            language = language,
            bookTitle = bookTitle,
            clubIdentity = clubIdentity,
            hasBothScopes = hasBothScopes,
            scope = scope,
            onBack = onBack,
            onChooseScope = onChooseScope,
        )
        ReactionsControlsBar(
            copy = copy,
            language = language,
            scope = scope,
            privacyFilter = privacyFilter,
            hasPersonalScope = hasPersonalScope,
            filterMenuOpen = filterMenuOpen,
            onFilterMenuChange = onFilterMenuChange,
            onFilter = onFilter,
            sort = sort,
            sortMenuOpen = sortMenuOpen,
            onSortMenuChange = onSortMenuChange,
            onSort = onSort,
            loading = loading,
            onJump = onJump,
        )
        if (showAddAction) {
            ReactionsAddAction(
                copy = copy,
                language = language,
                enabled = addEnabled,
                sparkleTrigger = sparkleTrigger,
                onAdd = onAdd,
            )
        }
    }
}
