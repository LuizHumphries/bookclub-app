package com.bookclub.app.feature.userbook.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bookclub.app.ui.theme.BookclubSpace
@Composable
internal fun SheetColumn(topInset: Dp? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .semantics { testTagsAsResourceId = true }
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(BookclubSpace.containerMargin)
            .padding(top = topInset?.let { it - BookclubSpace.containerMargin } ?: 0.dp),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
    ) {
        content()
        Spacer(Modifier.height(BookclubSpace.s2))
    }
}
