package com.bookclub.app.feature.reactions.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.bookclub.app.feature.clubs.vault.SafetyReportSheet
import com.bookclub.app.feature.reactions.state.ReactionsModel
import com.bookclub.app.ui.LocalBookclubSheetDismissAllowed
import com.bookclub.app.ui.LocalDismiss

/** Native sheet presentation for the report targets owned by a Reactions route. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReactionsReportSheets(model: ReactionsModel) {
    model.pageReactionReportTarget?.let { target ->
        val dismiss = model::clearPageReactionReport
        val dismissAllowed = remember { mutableStateOf(true) }
        val sheetState = rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
            confirmValueChange = { dismissAllowed.value },
        )
        ModalBottomSheet(
            onDismissRequest = { if (dismissAllowed.value) dismiss() },
            sheetState = sheetState,
            modifier = Modifier.semantics { testTagsAsResourceId = true }.testTag("safety-report.sheet"),
        ) {
            com.bookclub.app.ui.NativeSheetPresentationEffect()
            CompositionLocalProvider(
                LocalDismiss provides dismiss,
                LocalBookclubSheetDismissAllowed provides dismissAllowed,
            ) {
                SafetyReportSheet(target, model.service.contractService)
            }
        }
    }
}
