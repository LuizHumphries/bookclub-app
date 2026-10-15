package com.bookclub.app.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.ui.theme.BookclubLayout

/**
 * Shared Material sheet host used by the signed-in shell and interaction regression tests.
 * Material can settle a sheet to Hidden before onDismissRequest runs, so the dismissal policy
 * must be enforced by confirmValueChange as well as by the callback that handles clean dismissals.
 */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun ProductSheetHost(
    sheet: ProductSheet,
    blocksDismissal: Boolean,
    issuedInviteId: String? = null,
    /** False when the sheet draws its own handle over full-bleed art. */
    showsDragHandle: Boolean = true,
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit,
) {
    key(sheet) {
        val opensExpanded = sheet.opensExpanded
        val latestBlocksDismissal by rememberUpdatedState(blocksDismissal)
        val modalSheetState = rememberModalBottomSheetState(
            skipPartiallyExpanded = opensExpanded,
            confirmValueChange = { targetValue ->
                targetValue != SheetValue.Hidden || !latestBlocksDismissal
            },
        )
        LaunchedEffect(sheet, issuedInviteId) {
            if (issuedInviteId != null) modalSheetState.expand()
        }
        LaunchedEffect(blocksDismissal, modalSheetState.targetValue) {
            // A dismiss gesture can start while the sheet is clean and be interrupted by a
            // draft or save becoming active before its hide animation finishes. Reverse that
            // in-flight transition so onDismissRequest cannot leave a hidden modal in place.
            if (blocksDismissal && modalSheetState.targetValue == SheetValue.Hidden) {
                modalSheetState.show()
            }
        }
        ModalBottomSheet(
            sheetState = modalSheetState,
            onDismissRequest = {
                if (!latestBlocksDismissal) onDismissRequest()
            },
            dragHandle = if (showsDragHandle) {
                { androidx.compose.material3.BottomSheetDefaults.DragHandle() }
            } else {
                null
            },
        ) {
            BoxWithConstraints(Modifier.fillMaxWidth().semantics { testTagsAsResourceId = true }) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(
                            max = if (opensExpanded) {
                                maxHeight * BookclubLayout.sheetMaxHeightFraction
                            } else {
                                maxHeight
                            },
                        ),
                ) {
                    content()
                }
            }
        }
    }
}
