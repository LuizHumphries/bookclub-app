package com.bookclub.app.feature.account

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.bookclub.app.ui.LocalDismiss
import com.bookclub.app.ui.theme.BookclubSpace

/** Native modal adapter for SwiftUI's sheet environment; account state remains in its model. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AccountSheet(onDismiss: () -> Unit, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

        CompositionLocalProvider(LocalDismiss provides onDismiss) {
            Column(modifier.semantics { testTagsAsResourceId = true }.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding()
                .padding(horizontal = BookclubSpace.containerMargin)
                .padding(top = BookclubSpace.stackMd, bottom = BookclubSpace.stackLg),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd), content = content)
        }
    }
}
