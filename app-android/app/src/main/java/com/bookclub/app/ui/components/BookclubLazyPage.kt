package com.bookclub.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.bookclub.app.ui.theme.BookclubPageDecoration
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.PageBackdrop

/**
 * Lazy counterpart to [BookclubPage] for destinations whose accepted projection can
 * contain hundreds of independently expandable rows. The background and shell insets
 * stay identical; only the content surface changes from an eager Column to a LazyColumn.
 */
@Composable
fun BookclubLazyPage(
    flow: BookclubPageFlow,
    backdrop: PageBackdrop,
    modifier: Modifier = Modifier,
    topPadding: Dp = BookclubSpace.stackMd,
    bottomPadding: Dp = BookclubSpace.pageEnd,
    itemSpacing: Dp = flow.sectionSpacing,
    decoration: BookclubPageDecoration = BookclubPageDecoration.None,
    content: LazyListScope.() -> Unit,
) {
    Box(modifier.fillMaxSize().background(BookclubThemeValues.colors.surface)) {
        if (decoration == BookclubPageDecoration.AuthPattern) {
            BookclubPatternBackground()
        }
        BookclubPageBackdrop(backdrop)
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .padding(horizontal = BookclubSpace.pageHorizontalInset),
            contentPadding = PaddingValues(top = topPadding, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(itemSpacing),
            content = content,
        )
    }
}
