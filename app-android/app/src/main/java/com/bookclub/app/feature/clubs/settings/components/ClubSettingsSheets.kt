package com.bookclub.app.feature.clubs.settings.components

import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.models.APIClub
import com.bookclub.app.feature.clubs.services.ClubService
import com.bookclub.app.feature.clubs.lifecycle.components.ClubDeleteSheet
import com.bookclub.app.feature.clubs.create.components.ClubRulesInfoSheet
import com.bookclub.app.ui.LocalDismiss

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClubSettingsSheets(club: APIClub, service: ClubService, copy: BookclubCopy, canDelete: Boolean,
    isShowingDelete: MutableState<Boolean>, isShowingRulesInfo: MutableState<Boolean>, onDeleted: () -> Unit,
    content: @Composable () -> Unit) {
    content()
    if (isShowingDelete.value) ModalBottomSheet(onDismissRequest = { isShowingDelete.value = false }) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

        CompositionLocalProvider(LocalDismiss provides { isShowingDelete.value = false }) {
            ClubDeleteSheet(club.id, club.visibleName(copy.text("clubRestrictedFallback")), service, copy, canDelete, onDeleted)
        }
    }
    if (isShowingRulesInfo.value) ModalBottomSheet(onDismissRequest = { isShowingRulesInfo.value = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

        CompositionLocalProvider(LocalDismiss provides { isShowingRulesInfo.value = false }) { ClubRulesInfoSheet(copy) }
    }
}
