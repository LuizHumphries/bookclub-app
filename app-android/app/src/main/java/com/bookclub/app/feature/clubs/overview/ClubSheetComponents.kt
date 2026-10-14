package com.bookclub.app.feature.clubs.overview

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.clubs.invitations.InvitationRevokeDialog
import com.bookclub.app.feature.clubs.lifecycle.ClubDeleteDialog
import com.bookclub.app.feature.clubs.members.ClubMemberConfirmDialog
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubTextButton
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
fun ClubConfirmationDialog(
    sheet: ProductSheet,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    when (sheet) {
        is ProductSheet.ClubDelete -> ClubDeleteDialog(sheet, state, copy, actions)
        is ProductSheet.ClubMemberConfirm -> ClubMemberConfirmDialog(sheet, state, copy, actions)
        is ProductSheet.InvitationRevoke -> InvitationRevokeDialog(sheet, state, copy, actions)
        else -> Unit
    }
}

@Composable
internal fun ClubDialogAction(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    destructive: Boolean = false,
) {
    val foreground = if (destructive) {
        BookclubThemeValues.colors.error
    } else {
        BookclubThemeValues.colors.primary
    }
    BookclubTextButton(
        label = label,
        onClick = onClick,
        enabled = enabled,
        isLoading = isLoading,
        color = foreground,
    )
}

@Composable
internal fun ClubMutationNotice(state: BookclubUiState, copy: ProductCopy) {
    state.product.clubs.mutationMessage?.let { BookclubNotice(it, state.product.clubs.mutationFailed) }
}

@Composable
internal fun CancelSheet(
    language: ProductLanguage,
    copy: ProductCopy,
    actions: BookclubActions,
    enabled: Boolean = true,
) {
    BookclubButton(
        copy.text("cancelAction", language),
        actions.dismissSheet,
        variant = BookclubButtonVariant.Text,
        size = BookclubButtonSize.Medium,
        enabled = enabled,
    )
}

@Composable
internal fun ClubSheetColumn(
    showOverscroll: Boolean = true,
    scrollState: ScrollState = rememberScrollState(),
    content: @Composable ColumnScope.() -> Unit,
) {
    val scrollModifier = if (showOverscroll) {
        Modifier.verticalScroll(scrollState)
    } else {
        Modifier.verticalScroll(scrollState, overscrollEffect = null)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(scrollModifier)
            .imePadding()
            .padding(BookclubSpace.containerMargin),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
    ) {
        content()
        Spacer(Modifier.height(BookclubSpace.s2))
    }
}
