package com.bookclub.app.feature.clubs.create

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.feature.sharedreading.*
import com.bookclub.app.ui.components.BookclubBackHeader
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.PageBackdrop

@Composable
fun EnterClubScreen(
    invitationToken: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    LaunchedEffect(invitationToken) {
        if (invitationToken.isNotBlank() && state.product.clubs.invitationToken != invitationToken) {
            actions.updateInvitationToken(invitationToken)
        }
    }
    BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None) {
        BookclubBackHeader(copy.text("backAction", state.language), actions.closeDetail)
        EnterClubContent(invitationToken.isNotBlank(), state, copy, actions)
    }
}
