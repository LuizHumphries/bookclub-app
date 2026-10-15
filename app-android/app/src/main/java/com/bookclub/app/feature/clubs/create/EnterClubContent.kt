package com.bookclub.app.feature.clubs.create

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.InvitationTokenPolicy
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.feature.sharedreading.*
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubField
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun EnterClubContent(
    isInbound: Boolean,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val clubs = state.product.clubs
    Text(copy.text("clubEnterTitle", language), style = BookclubThemeValues.type.headlineLarge)
    Text(
        copy.text(if (isInbound) "clubInviteJoinBody" else "clubEnterSubtitle", language),
        style = BookclubThemeValues.type.bodyLarge,
        color = BookclubThemeValues.colors.onSurfaceVariant,
    )
    BookclubField(
        label = copy.text("clubEnterTokenLabel", language),
        placeholder = copy.text("clubEnterTokenPlaceholder", language),
        value = clubs.invitationToken,
        onValueChange = actions.updateInvitationToken,
        errorMessage = clubs.invitationError,
        enabled = !isInbound && !clubs.isAcceptingInvitation,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Go),
        keyboardActions = KeyboardActions(onGo = { actions.acceptInvitation(null) }),
    )
    BookclubButton(
        copy.text(if (isInbound) "clubInviteJoinAction" else "clubEnterAction", language),
        onClick = { actions.acceptInvitation(null) },
        enabled = InvitationTokenPolicy.isValid(clubs.invitationToken.trim()) && !clubs.isAcceptingInvitation,
        isLoading = clubs.isAcceptingInvitation,
        size = BookclubButtonSize.Medium,
    )
}
