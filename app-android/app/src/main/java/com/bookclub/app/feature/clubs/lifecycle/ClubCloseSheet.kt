package com.bookclub.app.feature.clubs.lifecycle

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.feature.clubs.models.displayName
import com.bookclub.app.feature.clubs.sheets.CancelSheet
import com.bookclub.app.feature.clubs.sheets.ClubMutationNotice
import com.bookclub.app.feature.clubs.sheets.ClubSheetColumn
import com.bookclub.app.feature.clubs.detail.models.clubCapabilities
import com.bookclub.app.feature.home.canReopenClub
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubCloseSheet(
    sheet: ProductSheet.ClubLifecycle,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val isReopen = sheet.action == "reopen"
    val isClose = sheet.action == "close"
    if (!isReopen && !isClose) return
    val snapshot = state.product.clubs.snapshots[sheet.clubId]
    val club = snapshot?.club ?: state.product.library.clubs.firstOrNull { it.id == sheet.clubId } ?: return
    val canConfirm = if (isReopen) {
        canReopenClub(club) && (snapshot == null || clubCapabilities(snapshot).canReopen)
    } else {
        snapshot?.let(::clubCapabilities)?.canClose == true
    }
    ClubSheetColumn {
        Text(
            copy.text(
                if (isReopen) "clubReopenTitle" else "clubCloseTitle",
                language,
                parameters = mapOf("name" to club.displayName(copy, language)),
            ),
            style = BookclubThemeValues.type.headlineMedium,
        )
        Text(
            copy.text(
                if (isReopen) "clubReopenBody" else "clubCloseBody",
                language,
                parameters = mapOf("name" to club.displayName(copy, language)),
            ),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        ClubMutationNotice(state, copy)
        BookclubButton(
            copy.text(if (isReopen) "clubReopenAction" else "clubCloseAction", language),
            onClick = { actions.closeOrReopenClub(sheet.clubId, isReopen) },
            variant = if (isReopen) BookclubButtonVariant.Solid else BookclubButtonVariant.Danger,
            enabled = canConfirm,
            isLoading = state.product.clubs.isMutating,
            leadingIcon = if (isReopen) Icons.Outlined.LockOpen else null,
        )
        CancelSheet(language, copy, actions, enabled = !state.product.clubs.isMutating)
    }
}
