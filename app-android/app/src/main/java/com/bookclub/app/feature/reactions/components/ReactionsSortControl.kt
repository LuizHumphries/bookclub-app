package com.bookclub.app.feature.reactions.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.reactions.ReactionsSort
import com.bookclub.app.ui.components.BookclubDropdownMenuItem

@Composable
internal fun ReactionsSortControl(
    copy: ProductCopy,
    language: ProductLanguage,
    sort: ReactionsSort,
    menuOpen: Boolean,
    onMenuChange: (Boolean) -> Unit,
    onSort: (ReactionsSort) -> Unit,
) {
    Box {
        ReactionsUtilityControl(
            label = if (sort == ReactionsSort.BookOrder) {
                copy.text("reactionsBookOrder", language)
            } else {
                copy.text("reactionsLatestFirst", language)
            },
            icon = Icons.Outlined.SwapVert,
            onClick = { onMenuChange(true) },
        )
        DropdownMenu(menuOpen, { onMenuChange(false) }) {
            BookclubDropdownMenuItem(
                label = copy.text("reactionsBookOrder", language),
                icon = Icons.Outlined.SwapVert,
                onClick = {
                    onSort(ReactionsSort.BookOrder)
                    onMenuChange(false)
                },
            )
            BookclubDropdownMenuItem(
                label = copy.text("reactionsLatestFirst", language),
                icon = Icons.Outlined.SwapVert,
                onClick = {
                    onSort(ReactionsSort.LatestFirst)
                    onMenuChange(false)
                },
            )
        }
    }
}
