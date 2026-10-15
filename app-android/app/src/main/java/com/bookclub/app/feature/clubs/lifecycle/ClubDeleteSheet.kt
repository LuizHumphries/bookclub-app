package com.bookclub.app.feature.clubs.lifecycle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.feature.clubs.models.displayName
import com.bookclub.app.feature.clubs.sheets.ClubDialogAction
import com.bookclub.app.feature.clubs.sheets.ClubMutationNotice
import com.bookclub.app.feature.clubs.detail.models.clubCapabilities
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubDeleteSheet(
    sheet: ProductSheet.ClubDelete,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[sheet.clubId]
    val canDelete = snapshot?.let(::clubCapabilities)?.canDelete == true
    val isMutating = state.product.clubs.isMutating
    AlertDialog(
        onDismissRequest = { if (!isMutating) actions.dismissSheet() },
        title = { Text(copy.text("clubDeleteTitle", language)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                Text(snapshot?.club?.displayName(copy, language).orEmpty(), style = BookclubThemeValues.type.bodyLarge)
                Text(
                    copy.text("clubDeleteBody", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
                if (!canDelete) BookclubNotice(copy.text("clubDeleteUnavailable", language), true)
                ClubMutationNotice(state, copy)
            }
        },
        confirmButton = {
            ClubDialogAction(
                label = copy.text("clubDeleteAction", language),
                onClick = { actions.deleteClub(sheet.clubId) },
                enabled = canDelete,
                isLoading = isMutating,
                destructive = true,
            )
        },
        dismissButton = {
            ClubDialogAction(
                copy.text("cancelAction", language),
                actions.dismissSheet,
                enabled = !isMutating,
            )
        },
    )
}
