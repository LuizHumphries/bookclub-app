package com.bookclub.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.bookclub.app.ui.theme.BookclubPageBackdropExtent
import com.bookclub.app.ui.theme.BookclubPageDecoration
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.PageBackdrop

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookclubPage(
    flow: BookclubPageFlow,
    backdrop: PageBackdrop,
    backdropExtent: BookclubPageBackdropExtent = BookclubPageBackdropExtent.Viewport,
    modifier: Modifier = Modifier,
    isRefreshing: Boolean = false,
    onRefresh: (() -> Unit)? = null,
    topPadding: Dp = BookclubSpace.stackMd,
    bottomPadding: Dp = BookclubSpace.pageEnd,
    decoration: BookclubPageDecoration = BookclubPageDecoration.None,
    content: @Composable ColumnScope.() -> Unit,
) {
    com.bookclub.app.ui.RecompositionProbe("BookclubPage")
    @Composable
    fun PageColumn() {
        val scrollModifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())

        if (backdropExtent == BookclubPageBackdropExtent.Content) {
            Box(scrollModifier) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = topPadding, bottom = bottomPadding),
                ) {
                    BookclubPageBackdrop(
                        mode = backdrop,
                        modifier = Modifier.matchParentSize(),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = BookclubSpace.pageHorizontalInset),
                        verticalArrangement = Arrangement.spacedBy(flow.sectionSpacing),
                        content = content,
                    )
                }
            }
        } else {
            Column(
                modifier = scrollModifier
                    .padding(horizontal = BookclubSpace.pageHorizontalInset)
                    .padding(top = topPadding, bottom = bottomPadding),
                verticalArrangement = Arrangement.spacedBy(flow.sectionSpacing),
                content = content,
            )
        }
    }

    @Composable
    fun PageBackground() {
        Box(Modifier.fillMaxSize().background(BookclubThemeValues.colors.surface)) {
            if (decoration == BookclubPageDecoration.AuthPattern) {
                BookclubPatternBackground()
            }
            BookclubPageBackdrop(backdrop)
            PageColumn()
        }
    }

    if (onRefresh == null) {
        Box(modifier.fillMaxSize()) { PageBackground() }
    } else {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = modifier.fillMaxSize().background(BookclubThemeValues.colors.surface),
        ) {
            PageBackground()
        }
    }
}
