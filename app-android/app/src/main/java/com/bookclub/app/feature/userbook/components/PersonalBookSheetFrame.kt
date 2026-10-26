package com.bookclub.app.feature.userbook.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.Dp
import com.bookclub.app.ui.components.BookclubNookArtBackground
import com.bookclub.app.ui.components.NookSheetHandle
import com.bookclub.app.ui.theme.BookclubNookArtMetric
import com.bookclub.app.ui.theme.BookclubSpace

/** Shared Nook bottom-sheet chrome (art backdrop, handle, scrolling padded column) for the book sheets. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PersonalBookSheetFrame(
    onDismiss: () -> Unit,
    tag: String,
    verticalSpacing: Dp,
    fillMaxHeight: Boolean = false,
    imePadding: Boolean = false,
    dismissLocked: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
            confirmValueChange = { !dismissLocked },
        ),
        modifier = Modifier.testTag(tag),
        dragHandle = null,
    ) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

        Box(
            modifier = (if (fillMaxHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                .semantics { testTagsAsResourceId = true },
        ) {
            BookclubNookArtBackground(Modifier.align(Alignment.TopCenter))
            NookSheetHandle(Modifier.align(Alignment.TopCenter))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (imePadding) Modifier.imePadding() else Modifier)
                    .verticalScroll(rememberScrollState())
                    .padding(top = BookclubNookArtMetric.contentTopInset)
                    .padding(horizontal = BookclubSpace.containerMargin)
                    .padding(bottom = BookclubSpace.containerMargin),
                verticalArrangement = Arrangement.spacedBy(verticalSpacing),
                content = content,
            )
        }
    }
}
